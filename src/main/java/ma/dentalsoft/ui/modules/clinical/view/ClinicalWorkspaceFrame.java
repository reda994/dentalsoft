package ma.dentalsoft.ui.modules.clinical.view;

import ma.dentalsoft.dto.clinical.ActeDTO;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.clinical.InterventionDTO;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.ui.modules.clinical.controller.ClinicalController;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ClinicalWorkspaceFrame extends JFrame {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ClinicalController controller;
    private final DefaultTableModel acteModel = model("ID", "Libellé", "Catégorie", "Tarif", "Actif");
    private final DefaultTableModel consultationModel = model("ID", "Dossier", "Médecin", "RDV", "Date", "Statut", "Observation");
    private final DefaultTableModel interventionModel = model("ID", "Acte", "Libellé figé", "Dent / zone", "Qté", "Prix unitaire", "Sous-total");
    private final JTable acteTable = new JTable(acteModel);
    private final JTable consultationTable = new JTable(consultationModel);
    private final JTable interventionTable = new JTable(interventionModel);
    private final DefaultTableModel statisticModel = model("Categorie", "Nombre interventions", "Quantite totale", "Montant total");
    private final JTable statisticTable = new JTable(statisticModel);
    private final JTextField statisticsDossierId = field();
    private final JTextField acteLibelle = field();
    private final JTextField acteCategorie = field();
    private final JTextField actePrix = field();
    private final JCheckBox acteActif = new JCheckBox("Actif", true);
    private final JTextField dossierId = field();
    private final JComboBox<PatientChoice> patientChoice = new JComboBox<>();
    private final JTextField rdvId = field();
    private final JTextArea observation = new JTextArea(3, 30);
    private final JComboBox<ConsultationChoice> consultationChoice = new JComboBox<>();
    private final JComboBox<ActeChoice> acteChoice = new JComboBox<>();
    private final JTextField dent = field();
    private final JTextField quantite = field();
    private final JLabel interventionTotal = new JLabel("Total : 0,00");
    private final JLabel status = new JLabel("Prêt");
    private Long selectedActeId;
    private boolean updatingConsultationChoice;
    private List<ActeDTO> actes = List.of();
    private List<ConsultationDTO> consultations = List.of();
    private List<InterventionDTO> interventions = List.of();

    public ClinicalWorkspaceFrame(ClinicalController controller) {
        this.controller = controller;
        setTitle("DentalSoft — Module clinique M4");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 680));
        setSize(1180, 760);
        setLocationRelativeTo(null);
        setContentPane(buildRoot());
        consultationChoice.addActionListener(event -> {
            if (!updatingConsultationChoice) refreshSelectedInterventions();
        });
        acteTable.getSelectionModel().addListSelectionListener(event -> selectActe());
        consultationTable.getSelectionModel().addListSelectionListener(event -> selectConsultation());
        interventionTable.getSelectionModel().addListSelectionListener(event -> selectIntervention());
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel title = new JLabel("Consultations, actes et interventions");
        title.setFont(Theme.font(Font.BOLD, 19));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);
        JButton close = Theme.secondaryButton("Fermer");
        close.addActionListener(event -> dispose());
        header.add(close, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(Font.BOLD, 13));
        tabs.addTab("Catalogue des actes", buildActesPanel());
        tabs.addTab("Consultations", buildConsultationsPanel());
        tabs.addTab("Interventions", buildInterventionsPanel());
        tabs.addTab("Statistiques par categorie", buildActStatisticsPanel());

        status.setFont(Theme.font(Font.PLAIN, 12));
        status.setForeground(Theme.TEXT_MUTED);
        root.add(header, BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildActesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(new EmptyBorder(14, 4, 4, 4));
        styleTable(acteTable);
        panel.add(new JScrollPane(acteTable), BorderLayout.CENTER);

        JPanel form = card(new GridBagLayout());
        GridBagConstraints c = constraints();
        addField(form, c, 0, "Libellé", acteLibelle);
        addField(form, c, 1, "Catégorie", acteCategorie);
        addField(form, c, 2, "Tarif (MAD)", actePrix);
        c.gridx = 1;
        c.gridy = 3;
        form.add(acteActif, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton create = Theme.primaryButton("Ajouter");
        create.addActionListener(event -> withActeValues(controller::createActe));
        JButton update = Theme.secondaryButton("Modifier");
        update.addActionListener(event -> {
            if (selectedActeId == null) {
                showMessage("Sélectionnez un acte.");
                return;
            }
            try {
                controller.updateActe(selectedActeId, acteLibelle.getText(), acteCategorie.getText(),
                        actePrix.getText(), acteActif.isSelected());
            } catch (RuntimeException ex) {
                showMessage(ex.getMessage());
            }
        });
        JButton deactivate = Theme.secondaryButton("Désactiver");
        deactivate.addActionListener(event -> {
            if (selectedActeId == null) {
                showMessage("Sélectionnez un acte.");
                return;
            }
            controller.deactivateActe(selectedActeId);
        });
        JButton refresh = Theme.secondaryButton("Actualiser");
        refresh.addActionListener(event -> refreshActesButton());
        buttons.add(create);
        buttons.add(update);
        buttons.add(deactivate);
        buttons.add(refresh);
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(buttons, c);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildConsultationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(new EmptyBorder(14, 4, 4, 4));
        styleTable(consultationTable);
        panel.add(new JScrollPane(consultationTable), BorderLayout.CENTER);

        JPanel form = card(new GridBagLayout());
        GridBagConstraints c = constraints();
        addField(form, c, 0, "Patient", patientChoice);
        addField(form, c, 1, "ID RDV (facultatif)", rdvId);
        observation.setLineWrap(true);
        observation.setWrapStyleWord(true);
        observation.setFont(Theme.font(Font.PLAIN, 13));
        observation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), new EmptyBorder(6, 8, 6, 8)));
        c.gridx = 0;
        c.gridy = 2;
        form.add(label("Observations"), c);
        c.gridx = 1;
        c.gridy = 2;
        c.fill = GridBagConstraints.BOTH;
        form.add(new JScrollPane(observation), c);
        c.fill = GridBagConstraints.HORIZONTAL;

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton create = Theme.primaryButton("Créer brouillon");
        create.addActionListener(event -> {
            try {
                PatientChoice selected = (PatientChoice) patientChoice.getSelectedItem();
                if (selected == null) { showMessage("Sélectionnez un patient."); return; }
                controller.createConsultationForPatient(selected.patient().id(),
                        parseOptionalId(rdvId.getText(), "ID RDV"), observation.getText());
            } catch (RuntimeException ex) {
                showMessage(ex.getMessage());
            }
        });
        JButton update = Theme.secondaryButton("Enregistrer observations");
        update.addActionListener(event -> updateSelectedConsultation());
        JButton validate = Theme.secondaryButton("Valider");
        validate.addActionListener(event -> {
            int row = consultationTable.getSelectedRow();
            if (row < 0) {
                showMessage("Sélectionnez une consultation.");
                return;
            }
            controller.validateConsultation((Long) consultationModel.getValueAt(consultationTable.convertRowIndexToModel(row), 0));
        });
        JButton refresh = Theme.secondaryButton("Actualiser");
        refresh.addActionListener(event -> refreshConsultationsButton());
        JButton refreshPatients = Theme.secondaryButton("Actualiser les patients");
        refreshPatients.addActionListener(event -> controller.refreshPatients());
        buttons.add(create);
        buttons.add(update);
        buttons.add(validate);
        buttons.add(refresh);
        buttons.add(refreshPatients);
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        form.add(buttons, c);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildInterventionsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(new EmptyBorder(14, 4, 4, 4));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(label("Consultation"));
        consultationChoice.setFont(Theme.font(Font.PLAIN, 13));
        consultationChoice.setPreferredSize(new Dimension(430, 34));
        top.add(consultationChoice);
        JButton refresh = Theme.secondaryButton("Actualiser");
        refresh.addActionListener(event -> refreshConsultationsButton());
        top.add(refresh);
        panel.add(top, BorderLayout.NORTH);

        styleTable(interventionTable);
        panel.add(new JScrollPane(interventionTable), BorderLayout.CENTER);

        JPanel form = card(new GridBagLayout());
        GridBagConstraints c = constraints();
        c.gridx = 0;
        c.gridy = 0;
        form.add(label("Acte"), c);
        c.gridx = 1;
        form.add(acteChoice, c);
        addField(form, c, 1, "Dent / zone", dent);
        addField(form, c, 2, "Quantité", quantite);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton add = Theme.primaryButton("Ajouter");
        add.addActionListener(event -> addIntervention(false));
        JButton update = Theme.secondaryButton("Modifier");
        update.addActionListener(event -> addIntervention(true));
        JButton delete = Theme.secondaryButton("Supprimer");
        delete.addActionListener(event -> deleteSelectedIntervention());
        buttons.add(add);
        buttons.add(update);
        buttons.add(delete);
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        form.add(buttons, c);
        c.gridy = 4;
        form.add(interventionTotal, c);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildActStatisticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(new EmptyBorder(14, 4, 4, 4));
        styleTable(statisticTable);
        panel.add(new JScrollPane(statisticTable), BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setOpaque(false);
        controls.add(label("ID dossier médical"));
        controls.add(statisticsDossierId);
        JButton dossier = Theme.primaryButton("Statistiques du dossier");
        dossier.addActionListener(event -> {
            try {
                controller.refreshActStatisticsForDossier(parseRequiredId(statisticsDossierId.getText(), "ID dossier"));
            } catch (RuntimeException ex) {
                showMessage(ex.getMessage());
            }
        });
        controls.add(dossier);
        JButton dashboard = Theme.secondaryButton("Tableau de bord global");
        dashboard.addActionListener(event -> {
            statisticsDossierId.setText("");
            controller.refreshActStatistics();
        });
        controls.add(dashboard);
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private void withActeValues(ActeAction action) {
        try {
            action.run(acteLibelle.getText(), acteCategorie.getText(), actePrix.getText());
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        }
    }

    private void updateSelectedConsultation() {
        int row = consultationTable.getSelectedRow();
        if (row < 0) {
            showMessage("Sélectionnez une consultation.");
            return;
        }
        ConsultationDTO selected = consultations.get(consultationTable.convertRowIndexToModel(row));
        try {
            Long dossier = parseRequiredId(dossierId.getText(), "ID dossier");
            Long rdv = parseOptionalId(rdvId.getText(), "ID RDV");
            controller.updateConsultation(new ConsultationDTO(selected.idConsultation(), dossier,
                    selected.idMedecin(), rdv, selected.dateConsultation(), observation.getText(), selected.statut()));
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        }
    }

    private void addIntervention(boolean update) {
        ConsultationChoice consultation = (ConsultationChoice) consultationChoice.getSelectedItem();
        ActeChoice acte = (ActeChoice) acteChoice.getSelectedItem();
        if (consultation == null || acte == null) {
            showMessage("Choisissez une consultation et un acte.");
            return;
        }
        Long selectedId = selectedInterventionId();
        if (update && selectedId == null) {
            showMessage("Sélectionnez une intervention.");
            return;
        }
        try {
            int quantity = Integer.parseInt(quantite.getText().trim());
            if (update)
                controller.updateIntervention(selectedId, consultation.id(), acte.acte().idActe(), dent.getText(), quantity);
            else controller.addIntervention(consultation.id(), acte.acte().idActe(), dent.getText(), quantity);
        } catch (RuntimeException ex) {
            showMessage("Quantité invalide : " + ex.getMessage());
        }
    }

    private void deleteSelectedIntervention() {
        Long id = selectedInterventionId();
        ConsultationChoice consultation = (ConsultationChoice) consultationChoice.getSelectedItem();
        if (id == null || consultation == null) {
            showMessage("Sélectionnez une intervention.");
            return;
        }
        if (Alert.confirm(this, "Supprimer cette intervention ?")) controller.deleteIntervention(id, consultation.id());
    }

    private Long selectedInterventionId() {
        int row = interventionTable.getSelectedRow();
        if (row < 0) return null;
        return (Long) interventionModel.getValueAt(interventionTable.convertRowIndexToModel(row), 0);
    }

    private void selectActe() {
        int row = acteTable.getSelectedRow();
        if (row < 0) return;
        ActeDTO acte = actes.get(acteTable.convertRowIndexToModel(row));
        selectedActeId = acte.idActe();
        acteLibelle.setText(acte.libelle());
        acteCategorie.setText(acte.categorie());
        actePrix.setText(acte.prixBase().toPlainString());
        acteActif.setSelected(acte.actif());
    }

    private void selectConsultation() {
        int row = consultationTable.getSelectedRow();
        if (row < 0) return;
        ConsultationDTO consultation = consultations.get(consultationTable.convertRowIndexToModel(row));
        dossierId.setText(String.valueOf(consultation.idDossier()));
        rdvId.setText(consultation.idRdv() == null ? "" : String.valueOf(consultation.idRdv()));
        observation.setText(consultation.observation() == null ? "" : consultation.observation());
    }

    private void selectIntervention() {
        int row = interventionTable.getSelectedRow();
        if (row < 0) return;
        InterventionDTO intervention = interventions.get(interventionTable.convertRowIndexToModel(row));
        dent.setText(intervention.dent() == null ? "" : intervention.dent());
        quantite.setText(String.valueOf(intervention.quantite()));
        for (int i = 0; i < acteChoice.getItemCount(); i++) {
            if (acteChoice.getItemAt(i).acte().idActe().equals(intervention.idActe())) {
                acteChoice.setSelectedIndex(i);
                break;
            }
        }
    }

    private void refreshSelectedInterventions() {
        ConsultationChoice choice = (ConsultationChoice) consultationChoice.getSelectedItem();
        if (choice != null) controller.refreshInterventions(choice.id());
    }

    private void refreshActesButton() {
        controller.refreshActes();
    }

    private void refreshConsultationsButton() {
        controller.refreshConsultations();
    }

    public void showActes(List<ActeDTO> values) {
        actes = List.copyOf(values);
        selectedActeId = null;
        acteModel.setRowCount(0);
        acteChoice.removeAllItems();
        for (ActeDTO acte : actes) {
            acteModel.addRow(new Object[]{acte.idActe(), acte.libelle(), acte.categorie(), acte.prixBase(), acte.actif()});
            if (acte.actif()) acteChoice.addItem(new ActeChoice(acte));
        }
    }

    public void showActStatistics(List<ActeCategoryStatisticDTO> values) {
        statisticModel.setRowCount(0);
        for (ActeCategoryStatisticDTO value : values) {
            statisticModel.addRow(new Object[]{value.categorie(), value.nombreInterventions(),
                    value.quantiteTotale(), value.montantTotal()});
        }
    }

    public void showConsultations(List<ConsultationDTO> values) {
        consultations = List.copyOf(values);
        consultationModel.setRowCount(0);
        Long previousId = ((ConsultationChoice) consultationChoice.getSelectedItem()) == null
                ? null : ((ConsultationChoice) consultationChoice.getSelectedItem()).id();
        updatingConsultationChoice = true;
        try {
            consultationChoice.removeAllItems();
            for (ConsultationDTO consultation : consultations) {
                consultationModel.addRow(new Object[]{consultation.idConsultation(), consultation.idDossier(),
                        consultation.idMedecin(), consultation.idRdv() == null ? "—" : consultation.idRdv(),
                        consultation.dateConsultation() == null ? "—" : DATE_FORMAT.format(consultation.dateConsultation()),
                        consultation.statut(), consultation.observation()});
                consultationChoice.addItem(new ConsultationChoice(consultation.idConsultation(),
                        consultation.idDossier(), consultation.statut()));
            }
            if (previousId != null) {
                for (int i = 0; i < consultationChoice.getItemCount(); i++) {
                    if (consultationChoice.getItemAt(i).id().equals(previousId)) consultationChoice.setSelectedIndex(i);
                }
            }
        } finally {
            updatingConsultationChoice = false;
        }
        refreshSelectedInterventions();
    }

    public void showPatients(PatientPageDto page) {
        Long previousId = patientChoice.getSelectedItem() instanceof PatientChoice current
                ? current.patient().id() : null;
        patientChoice.removeAllItems();
        for (PatientSummaryDto patient : page.elements()) {
            if (patient.archive()) continue;
            PatientChoice choice = new PatientChoice(patient);
            patientChoice.addItem(choice);
            if (previousId != null && previousId.equals(patient.id())) patientChoice.setSelectedItem(choice);
        }
        if (patientChoice.getItemCount() == 0) showMessage("Aucun patient actif disponible.");
    }

    public void showInterventions(List<InterventionDTO> values, BigDecimal total) {
        interventions = List.copyOf(values);
        interventionModel.setRowCount(0);
        for (InterventionDTO intervention : interventions) {
            BigDecimal subtotal = intervention.prixUnitaire().multiply(BigDecimal.valueOf(intervention.quantite()))
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            interventionModel.addRow(new Object[]{intervention.idIntervention(), intervention.idActe(),
                    intervention.libelleActeSnapshot(), intervention.dent(), intervention.quantite(),
                    intervention.prixUnitaire(), subtotal});
        }
        interventionTotal.setText("Total : " + total.toPlainString() + " MAD");
    }

    public void setBusy(boolean busy) {
        status.setText(busy ? "Opération en cours…" : "Prêt");
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public void showMessage(String message) {
        Alert.info(this, message == null || message.isBlank() ? "Opération terminée." : message);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void styleTable(JTable table) {
        table.setFont(Theme.font(Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(false);
        table.setFillsViewportHeight(true);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.TEXT);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        table.getTableHeader().setForeground(Theme.PRIMARY);
        table.getTableHeader().setReorderingAllowed(false);
    }

    private static JTextField field() {
        JTextField field = new JTextField();
        field.setFont(Theme.font(Font.PLAIN, 13));
        field.setPreferredSize(new Dimension(220, 34));
        return field;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 12));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        return panel;
    }

    private static GridBagConstraints constraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    private static void addField(JPanel panel, GridBagConstraints c, int row, String title, JComponent field) {
        c.gridwidth = 1;
        c.gridx = 0;
        c.gridy = row;
        panel.add(label(title), c);
        c.gridx = 1;
        panel.add(field, c);
    }

    private static Long parseRequiredId(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " obligatoire");
        return Long.parseLong(value.trim());
    }

    private static Long parseOptionalId(String value, String fieldName) {
        if (value == null || value.isBlank()) return null;
        return parseRequiredId(value, fieldName);
    }

    @FunctionalInterface
    private interface ActeAction {
        void run(String libelle, String categorie, String prix);
    }

    private record ConsultationChoice(Long id, Long dossierId, String statut) {
        @Override
        public String toString() {
            return "Consultation #" + id + " — dossier " + dossierId + " (" + statut + ")";
        }
    }

    private record PatientChoice(PatientSummaryDto patient) {
        @Override public String toString() {
            return patient.id() + " — " + patient.prenom() + " " + patient.nom();
        }
    }

    private record ActeChoice(ActeDTO acte) {
        @Override
        public String toString() {
            return acte.libelle() + " — " + acte.prixBase() + " MAD";
        }
    }
}
