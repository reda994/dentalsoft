package ma.dentalsoft.ui.modules.billing.view;

import ma.dentalsoft.domain.billing.FactureEnregistree;
import ma.dentalsoft.domain.billing.Paiement;
import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FacturationDialog extends JDialog {
    private static final Logger LOGGER = Logger.getLogger(FacturationDialog.class.getName());
    private final GestionFacturation service;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"N°", "Patient", "Statut", "Total MAD", "Payé MAD", "Reste MAD"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(modele);
    private final JComboBox<PatientChoice> patient = new JComboBox<>();
    private final JCheckBox impayees = new JCheckBox("Impayées");
    private final JLabel statut = new JLabel(" ");
    private final JPanel commandes = new JPanel(new GridLayout(0, 4, 6, 6));
    private List<FactureEnregistree> factures = List.of();
    private int page;

    public FacturationDialog(JFrame parent, GestionFacturation service, boolean peutModifier,
                             PatientController patients) {
        super(parent, "Facturation", true);
        this.service = service;
        var panneau = new JPanel(new BorderLayout(8, 8));
        panneau.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var filtre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtre.add(new JLabel("Patient"));
        filtre.add(patient);
        filtre.add(impayees);
        var actualiser = Theme.secondaryButton("Rechercher");
        actualiser.addActionListener(e -> charger(0));
        filtre.add(actualiser);
        panneau.add(filtre, BorderLayout.NORTH);
        panneau.add(new JScrollPane(table), BorderLayout.CENTER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        ajouter("Précédente", () -> charger(Math.max(0, page - 1)));
        ajouter("Suivante", () -> { if (factures.size() == 50) charger(page + 1); });
        ajouter("Détail et paiements", this::details);
        ajouter("Situation patient", this::situation);
        commandes.setLayout(new GridLayout(0, 4, 5, 5));
        ajouter("Imprimer facture", () -> imprimer(selection().id(), null));
        ajouter("Imprimer reçu", this::choisirRecu);
        if (peutModifier) {
            ajouter("Nouvelle facture", this::creer);
            ajouter("Valider", this::valider);
            ajouter("Encaisser", this::encaisser);
            ajouter("Annuler la facture", this::annuler);
        }
        var bas = new JPanel(new BorderLayout(4, 4));
        bas.add(commandes, BorderLayout.NORTH);
        bas.add(statut, BorderLayout.SOUTH);
        panneau.add(bas, BorderLayout.SOUTH);
        setContentPane(panneau);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(960, 490);
        setLocationRelativeTo(parent);
        charger(0);
        chargerPatients(patients);
    }

    private void chargerPatients(PatientController patients) {
        new SwingWorker<List<PatientSummaryDto>, Void>() {
            @Override protected List<PatientSummaryDto> doInBackground() {
                return patients.search("", false, 0, 200, PatientSortField.NOM, SortDirection.ASC).elements();
            }
            @Override protected void done() {
                try {
                    patient.addItem(new PatientChoice(null));
                    for (PatientSummaryDto value : get()) patient.addItem(new PatientChoice(value));
                    charger(0);
                } catch (Exception ex) {
                    LOGGER.log(Level.SEVERE, "Échec du chargement des patients pour la facturation", ex);
                    erreur("Impossible de charger les patients : " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void ajouter(String titre, Runnable action) {
        var bouton = Theme.secondaryButton(titre);
        bouton.addActionListener(e -> {
            if (!table.isEnabled()) return;
            try { action.run(); } catch (IllegalArgumentException | ServiceException ex) {
                LOGGER.log(Level.WARNING, "Opération de facturation refusée", ex);
                erreur(ex.getMessage());
            }
        });
        commandes.add(bouton);
    }

    private void charger(int numeroPage) {
        if (!table.isEnabled()) return;
        try {
            PatientChoice selected = (PatientChoice) patient.getSelectedItem();
            Long filtre = patientFilterId(selected);
            boolean filtreImpayees = impayees.isSelected();
            traiter(() -> service.lister(filtre, filtreImpayees, numeroPage), resultat -> {
                page = numeroPage;
                factures = resultat;
                modele.setRowCount(0);
                for (var f : factures) {
                    modele.addRow(new Object[]{f.numero(), f.patient(), f.statut(), f.total(), f.paye(), f.reste()});
                }
                statut.setText("Page " + (page + 1) + " · " + factures.size() + " facture(s)");
            });
        } catch (IllegalArgumentException ex) {
            LOGGER.log(Level.WARNING, "Filtre de facturation invalide", ex);
            erreur(ex.getMessage());
        }
    }

    private void creer() {
        String saisie = JOptionPane.showInputDialog(this, "Identifiant de la consultation validée");
        if (saisie == null) return;
        long id = consultationId(saisie);
        traiter(() -> service.creer(id), resultat -> charger(0));
    }

    private void valider() {
        var facture = selection();
        if (JOptionPane.showConfirmDialog(this, "Valider la facture de " + facture.total()
                + " MAD ?", "Validation", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            traiter(() -> { service.valider(facture.id()); return null; }, resultat -> charger(page));
        }
    }

    private void annuler() {
        var facture = selection();
        String motif = JOptionPane.showInputDialog(this, "Motif d’annulation de " + facture.numero());
        if (motif != null) {
            traiter(() -> { service.annuler(facture.id(), motif); return null; }, resultat -> charger(page));
        }
    }

    private void encaisser() {
        var facture = selection();
        var montant = new JTextField();
        var mode = new JComboBox<>(Paiement.Mode.values());
        var reference = new JTextField("PAY-" + UUID.randomUUID());
        var champs = new JPanel(new GridLayout(0, 1, 3, 3));
        champs.add(new JLabel("Reste à payer : " + facture.reste() + " MAD"));
        champs.add(new JLabel("Montant MAD"));
        champs.add(montant);
        champs.add(new JLabel("Mode"));
        champs.add(mode);
        champs.add(new JLabel("Référence (à conserver en cas de nouvelle tentative)"));
        champs.add(reference);
        if (JOptionPane.showConfirmDialog(this, champs, "Encaissement", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) return;
        BigDecimal valeur;
        try {
            valeur = new BigDecimal(montant.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Saisissez un montant valide.");
        }
        var selectionMode = (Paiement.Mode) mode.getSelectedItem();
        String cle = reference.getText();
        traiter(() -> service.encaisser(facture.id(), valeur, selectionMode, cle), resultat -> charger(page));
    }

    private void situation() {
        PatientChoice selected = (PatientChoice) patient.getSelectedItem();
        long id = selected == null || selected.patient() == null ? selection().idPatient() : selected.patient().id();
        traiter(() -> service.getSituation(id), resultat ->
                JOptionPane.showMessageDialog(this, "Facturé : " + resultat.facture() + " MAD\nPayé : "
                        + resultat.paye() + " MAD\nReste à payer : " + resultat.reste() + " MAD\n"
                        + resultat.facturesPayees() + " payée(s), " + resultat.facturesImpayees() + " impayée(s)"));
    }

    private void imprimer(long facture, Long paiement) {
        traiter(() -> service.document(facture, paiement),
                doc -> new ma.dentalsoft.ui.view.printing.HtmlPrintEngine().preview(this, doc));
    }

    private void choisirRecu() {
        long id = selection().id();
        traiter(() -> service.historique(id), paiements -> {
            if (paiements.isEmpty()) {
                erreur("Aucun paiement pour cette facture.");
                return;
            }
            var choix = new JComboBox<String>();
            for (var p : paiements) choix.addItem(p.date() + " — " + p.montant() + " MAD — " + p.reference());
            if (JOptionPane.showConfirmDialog(this, choix, "Choisir le reçu", JOptionPane.OK_CANCEL_OPTION)
                    == JOptionPane.OK_OPTION) imprimer(id, paiements.get(choix.getSelectedIndex()).id());
        });
    }

    private void details() {
        var facture = selection();
        traiter(() -> {
            var texte = new StringBuilder(facture.numero()).append("\n").append(facture.patient()).append("\n");
            if (facture.motifAnnulation() != null) texte.append("Motif : ").append(facture.motifAnnulation()).append("\n");
            texte.append("\nLignes de facture\n");
            for (var l : service.lignes(facture.id())) {
                texte.append(l.libelle()).append(" · ").append(l.quantite()).append(" × ")
                        .append(l.prixUnitaire()).append(" = ").append(l.sousTotal()).append(" MAD\n");
            }
            texte.append("\nHistorique des paiements\n");
            for (var p : service.historique(facture.id())) {
                texte.append(p.date()).append(" · ").append(p.reference()).append(" · ").append(p.mode())
                        .append(" · ").append(p.montant()).append(" MAD · Auteur #").append(p.idAuteur()).append("\n");
            }
            return texte.toString();
        }, texte -> {
            var zone = new JTextArea(texte, 16, 62);
            zone.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(zone), "Détail de la facture", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private FactureEnregistree selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) throw new IllegalArgumentException("Sélectionnez une facture.");
        return factures.get(table.convertRowIndexToModel(ligne));
    }

    private static long identifiant(String texte) {
        try {
            long id = Long.parseLong(texte.trim());
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {}
        throw new IllegalArgumentException("Saisissez un identifiant numérique positif.");
    }

    static Long patientFilterId(PatientChoice selected) {
        return selected == null || selected.patient() == null ? null : selected.patient().id();
    }

    static long consultationId(String texte) { return identifiant(texte); }

    record PatientChoice(PatientSummaryDto patient) {
        @Override public String toString() { return patient == null ? "Tous les patients" : patient.id() + " — " + patient.prenom() + " " + patient.nom(); }
    }

    private <T> void traiter(Callable<T> operation, Consumer<T> afficher) {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        table.setEnabled(false);
        for (var composant : commandes.getComponents()) composant.setEnabled(false);
        statut.setText("Chargement…");
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }

            @Override protected void done() {
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                table.setEnabled(true);
                for (var composant : commandes.getComponents()) composant.setEnabled(true);
                statut.setText(" ");
                try {
                    T resultat = get();
                    if (isDisplayable()) afficher.accept(resultat);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    var cause = ex.getCause();
                    LOGGER.log(Level.SEVERE, "Échec d’une opération JDBC de facturation", cause == null ? ex : cause);
                    if (isDisplayable()) erreur(cause instanceof ServiceException
                            && !(cause.getCause() instanceof java.sql.SQLException && cause.getMessage().startsWith("Échec de la transaction"))
                            ? cause.getMessage() : "L’opération a échoué. Vérifiez la connexion et le schéma de facturation.");
                }
            }
        }.execute();
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Facturation", JOptionPane.WARNING_MESSAGE);
    }
}
