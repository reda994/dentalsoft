package ma.dentalsoft.ui.modules.clinical.controller;

import ma.dentalsoft.dto.clinical.ActeDTO;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.clinical.InterventionDTO;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.service.clinical.ClinicalModule;
import ma.dentalsoft.ui.modules.clinical.view.ClinicalWorkspaceFrame;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class ClinicalController {
    private final ClinicalModule module;
    private final Queue<Runnable> pendingOperations = new ArrayDeque<>();
    private ClinicalWorkspaceFrame view;
    private boolean operationRunning;

    public ClinicalController(ClinicalModule module) {
        if (module == null) throw new IllegalArgumentException("ClinicalModule est obligatoire");
        this.module = module;
    }

    public void open() {
        if (view == null || !view.isDisplayable()) view = new ClinicalWorkspaceFrame(this);
        view.setVisible(true);
        refreshActes();
        refreshConsultations();
        refreshActStatistics();
        refreshPatients();
    }

    public void refreshActes() {
        execute(() -> module.actes().findAll(), view::showActes, null);
    }

    public void refreshActStatistics() {
        execute(() -> module.interventions().statisticsByActCategory(), view::showActStatistics, null);
    }

    public void refreshActStatisticsForDossier(Long idDossier) {
        execute(() -> module.interventions().statisticsByActCategoryForDossier(idDossier),
                view::showActStatistics, "Statistiques du dossier médical");
    }

    public List<ActeCategoryStatisticDTO> loadActStatistics(Long idDossier) {
        return idDossier == null
                ? module.interventions().statisticsByActCategory()
                : module.interventions().statisticsByActCategoryForDossier(idDossier);
    }

    public void createActe(String libelle, String categorie, String prix) {
        execute(() -> module.actes().create(new ActeDTO(null, libelle, categorie,
                        new BigDecimal(prix), true)),
                ignored -> {
                    view.showMessage("Acte ajouté.");
                    refreshActes();
                }, "Création de l'acte");
    }

    public void updateActe(Long id, String libelle, String categorie, String prix, boolean actif) {
        execute(() -> module.actes().update(new ActeDTO(id, libelle, categorie,
                        new BigDecimal(prix), actif)),
                changed -> {
                    view.showMessage(changed ? "Acte modifié." : "Aucun acte modifié.");
                    refreshActes();
                },
                "Modification de l'acte");
    }

    public void deactivateActe(Long id) {
        execute(() -> module.actes().deactivate(id),
                changed -> {
                    view.showMessage(changed ? "Acte désactivé." : "Acte déjà désactivé ou introuvable.");
                    refreshActes();
                },
                "Désactivation de l'acte");
    }

    public void refreshConsultations() {
        execute(() -> module.consultations().findAll(), view::showConsultations, null);
    }

    public void refreshPatients() {
        execute(module::selectablePatients, view::showPatients, null);
    }

    public Long dossierIdForPatient(long patientId) { return module.dossierIdForPatient(patientId); }

    public void createConsultation(Long idDossier, Long idRdv, String observation) {
        execute(() -> module.consultations().create(new ConsultationDTO(null, idDossier, null, idRdv,
                        LocalDateTime.now(), observation, "BROUILLON")),
                ignored -> {
                    view.showMessage("Consultation créée en brouillon.");
                    refreshConsultations();
                },
                "Création de la consultation");
    }

    public void createConsultationForPatient(Long patientId, Long idRdv, String observation) {
        execute(() -> {
            Long dossierId = module.dossierIdForPatient(patientId);
            return module.consultations().create(new ConsultationDTO(null, dossierId, null, idRdv,
                    LocalDateTime.now(), observation, "BROUILLON"));
        }, result -> {
            view.showMessage("Consultation créée pour le patient sélectionné.");
            refreshConsultations();
        }, null);
    }

    public void updateConsultation(ConsultationDTO consultation) {
        execute(() -> module.consultations().update(consultation),
                changed -> {
                    view.showMessage(changed ? "Consultation modifiée." : "Aucune modification enregistrée.");
                    refreshConsultations();
                },
                "Modification de la consultation");
    }

    public void validateConsultation(Long id) {
        execute(() -> module.consultations().validate(id),
                changed -> {
                    view.showMessage(changed ? "Consultation validée." : "Consultation déjà validée.");
                    refreshConsultations();
                },
                "Validation de la consultation");
    }

    public void refreshInterventions(Long consultationId) {
        if (consultationId == null) {
            view.showInterventions(List.of(), BigDecimal.ZERO.setScale(2));
            return;
        }
        execute(() -> {
            List<InterventionDTO> interventions = module.interventions().findByConsultationId(consultationId);
            BigDecimal total = module.interventions().calculateConsultationTotal(consultationId);
            return new InterventionList(interventions, total);
        }, result -> view.showInterventions(result.interventions(), result.total()), null);
    }

    public void addIntervention(Long consultationId, Long acteId, String dent, int quantite) {
        execute(() -> module.interventions().add(new InterventionDTO(null, consultationId, acteId,
                        null, dent, quantite, null)),
                ignored -> {
                    view.showMessage("Intervention ajoutée.");
                    refreshInterventions(consultationId);
                },
                "Ajout de l'intervention");
    }

    public void updateIntervention(Long id, Long consultationId, Long acteId, String dent, int quantite) {
        execute(() -> module.interventions().update(new InterventionDTO(id, consultationId, acteId,
                        null, dent, quantite, null)),
                changed -> {
                    view.showMessage(changed ? "Intervention modifiée." : "Aucune modification enregistrée.");
                    refreshInterventions(consultationId);
                },
                "Modification de l'intervention");
    }

    public void deleteIntervention(Long id, Long consultationId) {
        execute(() -> module.interventions().delete(id),
                ignored -> {
                    view.showMessage("Intervention supprimée.");
                    refreshInterventions(consultationId);
                },
                "Suppression de l'intervention");
    }

    private <T> void execute(ThrowingSupplier<T> operation, Consumer<T> onSuccess, String action) {
        pendingOperations.add(() -> start(operation, onSuccess, action));
        runNext();
    }

    private <T> void start(ThrowingSupplier<T> operation, Consumer<T> onSuccess, String action) {
        operationRunning = true;
        if (view != null) view.setBusy(true);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.get();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) onSuccess.accept(result);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError(action, e);
                } catch (ExecutionException e) {
                    showError(action, e.getCause() == null ? e : e.getCause());
                } finally {
                    operationRunning = false;
                    runNext();
                }
            }
        }.execute();
    }

    private void runNext() {
        if (!operationRunning && !pendingOperations.isEmpty()) {
            pendingOperations.remove().run();
        } else if (!operationRunning && view != null) {
            view.setBusy(false);
        }
    }

    private void showError(String action, Throwable error) {
        String prefix = action == null ? "Opération clinique" : action;
        Alert.error(view, prefix + " : " + (error.getMessage() == null ? "échec" : error.getMessage()));
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }

    private record InterventionList(List<InterventionDTO> interventions, BigDecimal total) {
    }
}
