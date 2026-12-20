package ma.dentalsoft.service.billing.impl;

import ma.dentalsoft.domain.billing.*;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.billing.FacturationRepository;
import ma.dentalsoft.repository.jdbc.billing.FacturationJdbc;
import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.service.billing.api.SituationFinanciereDTO;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.service.shared.transaction.TransactionCallback;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class GestionFacturationJdbc implements GestionFacturation {
    private final Connection connection;
    private final FacturationRepository repository;
    private final JdbcTransactionManager transactions;

    private final Supplier<UserPrincipal> session;

    public GestionFacturationJdbc(Connection connection, JdbcTransactionManager transactions,
                                  Supplier<UserPrincipal> session) {
        this.connection = connection;
        this.repository = new FacturationJdbc(connection);
        this.transactions = transactions;
        this.session = java.util.Objects.requireNonNull(session);
    }

    @Override
    public Facture preparerFacture(long idConsultation) {
        return executer("BILLING_READ", () -> preparer(idConsultation));
    }

    @Override
    public long creer(long consultation) {
        return executer("BILLING_WRITE", () -> {
            Facture facture = preparer(consultation);
            try {
                return repository.creer(facture, "FAC-" + UUID.randomUUID());
            } catch (SQLIntegrityConstraintViolationException ex) {
                if (ex.getErrorCode() == 1062) {
                    throw new ServiceException("Une facture active existe déjà pour cette consultation.", ex);
                }
                throw ex;
            }
        });
    }

    @Override
    public void valider(long id) {
        executer("BILLING_WRITE", () -> {
            var facture = repository.facture(id, true);
            if (facture.statut() != FactureEnregistree.Statut.BROUILLON || facture.total().signum() <= 0
                    || repository.lignes(id).isEmpty()) {
                throw new ServiceException("Seul un brouillon avec des lignes et un total positif peut être validé.");
            }
            repository.valider(id);
            return null;
        });
    }

    @Override
    public void annuler(long id, String motif) {
        executer("BILLING_WRITE", () -> {
            String raison = texte(motif, 500, "Motif d’annulation requis (500 caractères maximum).");
            var facture = repository.facture(id, true);
            if (facture.statut() == FactureEnregistree.Statut.ANNULEE || !repository.historique(id).isEmpty()) {
                throw new ServiceException("Seule une facture active sans paiement peut être annulée.");
            }
            repository.annuler(id, raison);
            return null;
        });
    }

    @Override
    public Paiement encaisser(long id, BigDecimal montant, Paiement.Mode mode, String reference) {
        return executer("BILLING_WRITE", () -> {
            long auteur = exiger("BILLING_WRITE").id();
            var valeur = montantValide(montant);
            String cle = texte(reference, 100, "Référence requise (100 caractères maximum).");
            if (mode == null) throw new ServiceException("Sélectionnez un mode de paiement.");
            var facture = repository.facture(id, true);
            var precedent = repository.paiement(cle);
            if (precedent.isPresent()) {
                var paiement = precedent.get();
                if (paiement.idFacture() == id && paiement.idAuteur() == auteur
                        && paiement.montant().compareTo(valeur) == 0 && paiement.mode() == mode) {
                    return paiement;
                }
                throw new ServiceException("Cette référence est déjà utilisée pour un autre paiement.");
            }
            if (facture.statut() != FactureEnregistree.Statut.VALIDEE || valeur.compareTo(facture.reste()) > 0) {
                throw new ServiceException("La facture doit être validée et le montant ne doit pas dépasser le reste.");
            }
            try {
                repository.encaisser(id, auteur, cle, valeur, mode);
            } catch (SQLIntegrityConstraintViolationException ex) {
                if ("23000".equals(ex.getSQLState()) && ex.getErrorCode() == 1062) {
                    throw new ServiceException("Cette référence de paiement est déjà utilisée.", ex);
                }
                throw ex;
            }
            return repository.paiement(cle).orElseThrow();
        });
    }

    @Override
    public List<FactureEnregistree> lister(Long patient, boolean impayees, int page) {
        return executer("BILLING_READ", () -> {
            if (page < 0 || patient != null && patient <= 0) throw new ServiceException("Filtre invalide.");
            return repository.lister(patient, impayees, 50L * page);
        });
    }

    @Override
    public List<LigneFacture> lignes(long facture) {
        return executer("BILLING_READ", () -> repository.lignes(facture));
    }

    @Override
    public List<Paiement> historique(long facture) {
        return executer("BILLING_READ", () -> repository.historique(facture));
    }

    @Override
    public SituationFinanciereDTO getSituation(long patient) {
        return executer("BILLING_READ", () -> {
            if (patient <= 0) throw new ServiceException("Identifiant patient invalide.");
            return repository.situation(patient);
        });
    }

    @Override
    public BigDecimal sumByPeriod(LocalDateTime debut, LocalDateTime fin) {
        return executer("BILLING_READ", () -> {
            if (exiger("BILLING_READ").role() != RoleType.MEDECIN) {
                throw new ServiceException("Les recettes globales sont réservées au médecin.");
            }
            if (debut == null || fin == null || !debut.isBefore(fin)) throw new ServiceException("Période invalide.");
            return repository.recettes(debut, fin);
        });
    }

    @Override
    public ma.dentalsoft.domain.printing.PrintDocument document(long id, Long paiement) {
        return executer("BILLING_READ", () -> {
            var facture = repository.facture(id, false);
            if (facture.statut() != FactureEnregistree.Statut.VALIDEE)
                throw new ServiceException("Seule une facture validée peut être imprimée.");
            if (paiement == null) return DocumentsFacturation.facture(facture, repository.lignes(id));
            var versement = repository.historique(id).stream().filter(p -> p.id() == paiement)
                    .findFirst().orElseThrow(() -> new ServiceException("Paiement absent de cette facture."));
            return DocumentsFacturation.recu(facture, versement);
        });
    }

    private Facture preparer(long id) throws SQLException {
        if (id <= 0 || !repository.verrouillerConsultationValidee(id)) {
            throw new ServiceException("La consultation doit exister et être validée.");
        }
        try {
            return new Facture(id, repository.interventions(id));
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(ex.getMessage(), ex);
        }
    }

    private <T> T executer(String droit, TransactionCallback<T> travail) {
        synchronized (connection) {
            exiger(droit);
            return transactions.execute(travail);
        }
    }

    private UserPrincipal exiger(String droit) {
        var utilisateur = session.get();
        if (utilisateur == null || utilisateur.id() == null || utilisateur.role() == RoleType.ADMIN
                || utilisateur.privileges() == null || !utilisateur.privileges().contains(droit)) {
            throw new ServiceException("Vous n’avez pas accès à cette opération de facturation.");
        }
        return utilisateur;
    }

    private static String texte(String valeur, int limite, String erreur) {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > limite) throw new ServiceException(erreur);
        return valeur.strip();
    }

    private static BigDecimal montantValide(BigDecimal montant) {
        try {
            if (montant != null && montant.signum() > 0) {
                var valeur = montant.setScale(2, RoundingMode.UNNECESSARY);
                if (valeur.precision() <= 12) return valeur;
            }
        } catch (ArithmeticException ex) {
            throw new ServiceException("Le paiement doit être exprimé au centime près.", ex);
        }
        throw new ServiceException("Le paiement doit être positif et tenir dans DECIMAL(12,2).");
    }
}
