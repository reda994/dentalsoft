package ma.dentalsoft.ui.modules.dashboard.view;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.domain.agenda.Indisponibilite;
import ma.dentalsoft.dto.agenda.request.IndisponibiliteRequest;
import ma.dentalsoft.dto.agenda.request.RdvRequest;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.ui.modules.billing.view.FacturationDialog;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.view.PatientManagementPanel;
import ma.dentalsoft.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.authentication.view.UserProfileDialog;
import ma.dentalsoft.ui.modules.clinical.ClinicalLauncher;
import ma.dentalsoft.ui.modules.clinical.DocumentationLauncher;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;
import ma.dentalsoft.ui.modules.administration.view.AdministrationDialogs;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Color;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MainWorkspaceFrame extends JFrame {
    private final AuthService authService;
    private final LoginController loginController;
    private UserPrincipal principal;
    private JButton userProfileBtn;
    private final PatientController patientController;
    private final AgendaController agendaController;
    private final Runnable logoutListener = this::onSessionInvalidated;
    private JTable agendaTable;
    private JTable queueTable;
    private JTable absenceTable;
    private DefaultTableModel agendaModel;
    private DefaultTableModel queueModel;
    private DefaultTableModel absenceModel;
    private JTextField dateFilter;
    private JTextField patientSearchField;
    private JComboBox<String> doctorFilter;
    private JComboBox<String> statusFilter;
    private JComboBox<String> periodFilter;
    private JButton editRdvButton;
    private JButton confirmRdvButton;
    private JButton cancelRdvButton;
    private JButton absentRdvButton;
    private JButton arrivalRdvButton;
    private JButton startRdvButton;
    private JButton finishRdvButton;
    private JButton startQueueButton;
    private JButton editAbsenceButton;
    private JButton deactivateAbsenceButton;
    private JButton affectedAppointmentsButton;

    public MainWorkspaceFrame(UserPrincipal principal, AuthService authService, LoginController loginController, PatientController patientController) {
        this.principal = principal;
        this.authService = authService;
        this.loginController = loginController;
        this.patientController = patientController;
        this.agendaController = ApplicationContext.getInstance().getBean(AgendaController.class);
        setTitle("DentalSoft V1.0 — Espace de Travail Cabinet Dentaire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setContentPane(buildRoot());
        SessionManager.addLogoutListener(logoutListener);
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel brand = new JLabel("DENTALSOFT — YOU SMILE");
        brand.setFont(Theme.font(Font.BOLD, 17));
        brand.setForeground(Color.WHITE);
        header.add(brand, BorderLayout.WEST);
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightPanel.setOpaque(false);
        addActionIf("USER_MANAGE", "Comptes", () -> AdministrationDialogs.users(this), rightPanel);
        addActionIf("CABINET_MANAGE", "Cabinet", () -> AdministrationDialogs.cabinet(this), rightPanel);
        addActionIf("EXPENSE_MANAGE", "Charges", () -> AdministrationDialogs.charges(this), rightPanel);
        if (principal.role() == RoleType.MEDECIN) addActionIf("BILLING_READ", "Finances", () -> AdministrationDialogs.report(this), rightPanel);

        userProfileBtn = Theme.secondaryButton("👤 " + principal.getNomComplet() + " (" + roleNames() + ")");
        userProfileBtn.addActionListener(e -> {
            UserProfileDialog dialog = new UserProfileDialog(this, authService, updatedPrincipal -> {
                principal = updatedPrincipal;
                userProfileBtn.setText("👤 " + principal.getNomComplet() + " (" + roleNames() + ")");
            });
            dialog.setVisible(true);
        });
        JButton logoutBtn = Theme.primaryButton("Déconnexion");
        logoutBtn.setBackground(Theme.ERROR);
        logoutBtn.addActionListener(e -> {
            if (Alert.confirm(this, "Voulez-vous vraiment fermer votre session ?")) {
                authService.logout();
            }
        });
        if (principal.role() != RoleType.ADMIN && principal.privileges() != null && principal.privileges().contains("BILLING_READ")) {
            JButton facturation = Theme.secondaryButton("Facturation");
            facturation.addActionListener(e -> {
                var service = ApplicationContext.getInstance().getBean(GestionFacturation.class);
                new FacturationDialog(this, service, principal.privileges().contains("BILLING_WRITE"), patientController).setVisible(true);
            });
            rightPanel.add(facturation);
        }
        if (principal.role() == RoleType.MEDECIN && principal.privileges() != null
                && principal.privileges().contains("CLINICAL_WRITE")) {
            JButton clinicalButton = Theme.secondaryButton("Module clinique");
            clinicalButton.addActionListener(e -> ClinicalLauncher.open(principal));
            rightPanel.add(clinicalButton);
            JButton documentsButton = Theme.secondaryButton("Documents médicaux");
            documentsButton.addActionListener(e -> DocumentationLauncher.open(principal));
            rightPanel.add(documentsButton);
        }
        if (principal.role() == RoleType.MEDECIN && principal.privileges() != null
                && principal.privileges().contains("CLINICAL_READ")) {
            JButton actStatisticsButton = Theme.secondaryButton("Statistiques des actes");
            actStatisticsButton.addActionListener(e -> ClinicalLauncher.showActStatistics(this, principal, null));
            rightPanel.add(actStatisticsButton);
        }
        rightPanel.add(userProfileBtn);
        rightPanel.add(logoutBtn);
        header.add(rightPanel, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);
        if (canUseAgenda()) root.add(buildM3(), BorderLayout.CENTER);
        else if (SessionManager.hasPrivilege("PATIENT_READ")) {
            root.add(new PatientManagementPanel(patientController), BorderLayout.CENTER);
        }
        else root.add(buildWelcome(), BorderLayout.CENTER);
        return root;
    }

    private boolean canUseAgenda() {
        return principal != null && (isDoctor() || isSecretary())
                && principal.privileges() != null && principal.privileges().contains("AGENDA_MANAGE");
    }

    private JPanel buildWelcome() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        JLabel title = new JLabel("Bienvenue dans votre espace, " + principal.getNomComplet());
        title.setFont(Theme.titleFont()); title.setForeground(Theme.PRIMARY); title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Sélectionnez une option dans l'en-tête pour gérer votre profil.");
        subtitle.setFont(Theme.subtitleFont()); subtitle.setForeground(Theme.TEXT_MUTED); subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title); card.add(Box.createVerticalStrut(8)); card.add(subtitle); body.add(card);
        return body;
    }

    private JComponent buildM3() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Agenda", buildAgenda());
        tabs.addTab("File d'attente", buildQueue());
        if (isDoctor()) tabs.addTab("Mes indisponibilités", buildAbsences());
        if (SessionManager.hasPrivilege("PATIENT_READ")) {
            tabs.addTab("Gestion des patients", new PatientManagementPanel(patientController));
        }
        return tabs;
    }

    private JPanel buildAgenda() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel filters = new JPanel(new GridLayout(2, 1, 0, 2)); filters.setBackground(Theme.SURFACE);
        JPanel criteria = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2)); criteria.setBackground(Theme.SURFACE);
        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setBackground(Theme.SURFACE);
        JPanel primaryActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); primaryActions.setBackground(Theme.SURFACE);
        JPanel statusActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); statusActions.setBackground(Theme.SURFACE);
        dateFilter = new JTextField(LocalDate.now().toString(), 10);
        patientSearchField = new JTextField(12);
        periodFilter = new JComboBox<>(new String[]{"Jour", "Semaine", "Mois"});
        doctorFilter = new JComboBox<>();
        statusFilter = new JComboBox<>(new String[]{"Tous", "En attente", "Confirmé", "Arrivé", "En consultation", "Terminé", "Annulé", "Absent"});
        if (isDoctor() && !isSecretary()) doctorFilter.addItem(principal.id() + " — Mon agenda");
        else { doctorFilter.addItem("Tous les médecins"); loadDoctors(doctorFilter); }
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshAgendaAndQueue());
        JButton searchPatient = Theme.secondaryButton("Rechercher"); searchPatient.addActionListener(e -> refreshAgenda());
        JButton add = Theme.primaryButton("Ajouter"); add.setEnabled(isSecretary() || isDoctor()); add.addActionListener(e -> editAppointment(0));
        editRdvButton = Theme.secondaryButton("Modifier"); editRdvButton.setEnabled(false); editRdvButton.addActionListener(e -> editSelectedAppointment());
        confirmRdvButton = Theme.secondaryButton("Confirmer"); confirmRdvButton.setEnabled(false); confirmRdvButton.addActionListener(e -> changeSelectedStatus("CONFIRME"));
        cancelRdvButton = Theme.secondaryButton("Annuler le rendez-vous"); cancelRdvButton.setEnabled(false); cancelRdvButton.addActionListener(e -> cancelSelectedAppointment());
        absentRdvButton = Theme.secondaryButton("Marquer absent"); absentRdvButton.setEnabled(false); absentRdvButton.addActionListener(e -> changeSelectedStatus("ABSENT"));
        arrivalRdvButton = Theme.secondaryButton("Enregistrer l'arrivée"); arrivalRdvButton.setEnabled(false); arrivalRdvButton.addActionListener(e -> changeSelectedStatus("ARRIVE"));
        startRdvButton = Theme.secondaryButton("Démarrer consultation"); startRdvButton.setEnabled(false); startRdvButton.addActionListener(e -> changeSelectedStatus("EN_COURS"));
        finishRdvButton = Theme.secondaryButton("Terminer consultation"); finishRdvButton.setEnabled(false); finishRdvButton.addActionListener(e -> changeSelectedStatus("TERMINE"));
        criteria.add(new JLabel("Date de référence")); criteria.add(dateFilter);
        criteria.add(new JLabel("Vue")); criteria.add(periodFilter);
        criteria.add(new JLabel("Médecin")); criteria.add(doctorFilter);
        criteria.add(new JLabel("Statut")); criteria.add(statusFilter);
        criteria.add(new JLabel("Patient")); criteria.add(patientSearchField); criteria.add(searchPatient);
        for (JButton b : new JButton[]{refresh, add, editRdvButton, confirmRdvButton, cancelRdvButton}) primaryActions.add(b);
        for (JButton b : new JButton[]{arrivalRdvButton, absentRdvButton, startRdvButton, finishRdvButton}) statusActions.add(b);
        actions.add(primaryActions);
        actions.add(statusActions);
        arrivalRdvButton.setToolTipText("Disponible le jour du rendez-vous, pour un rendez-vous en attente ou confirmé.");
        absentRdvButton.setToolTipText("Disponible après l'heure de fin d'un rendez-vous non annulé.");
        startRdvButton.setToolTipText("Disponible après l'enregistrement de l'arrivée, le jour du rendez-vous.");
        finishRdvButton.setToolTipText("Disponible lorsqu'une consultation est en cours.");
        filters.add(criteria);
        filters.add(actions);
        panel.add(filters, BorderLayout.NORTH);
        agendaModel = model("ID", "Patient", "Médecin", "Date", "Début", "Fin", "Motif", "Statut"); agendaTable = new JTable(agendaModel); agendaTable.setDefaultEditor(Object.class, null); agendaTable.setAutoCreateRowSorter(true);
        agendaTable.getColumnModel().getColumn(7).setCellRenderer(new StatusCellRenderer());
        agendaTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateAgendaActionButtons();
        });
        panel.add(new JScrollPane(agendaTable), BorderLayout.CENTER);
        dateFilter.addActionListener(e -> refreshAgendaAndQueue());
        patientSearchField.addActionListener(e -> refreshAgenda());
        periodFilter.addActionListener(e -> refreshAgendaAndQueue());
        doctorFilter.addActionListener(e -> refreshAgendaAndQueue());
        statusFilter.addActionListener(e -> refreshAgendaAndQueue());
        refreshAgenda();
        return panel;
    }

    private JPanel buildQueue() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setBackground(Theme.SURFACE);
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshAgendaAndQueue());
        startQueueButton = Theme.secondaryButton("Démarrer consultation"); startQueueButton.setEnabled(false); startQueueButton.addActionListener(e -> queueTransition("EN_COURS"));
        actions.add(refresh); actions.add(startQueueButton); panel.add(actions, BorderLayout.NORTH);
        queueModel = model("N°", "ID", "Patient", "Médecin", "Début prévu", "Arrivée", "Statut"); queueTable = new JTable(queueModel); queueTable.setDefaultEditor(Object.class, null);
        queueTable.getColumnModel().getColumn(6).setCellRenderer(new StatusCellRenderer());
        queueTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateQueueActionButtons();
        });
        panel.add(new JScrollPane(queueTable), BorderLayout.CENTER);
        refreshQueue(); return panel;
    }

    private void updateAgendaActionButtons() {
        int selected = agendaTable == null ? -1 : agendaTable.getSelectedRow();
        boolean canManageAppointments = isSecretary() || isDoctor();
        if (editRdvButton != null) editRdvButton.setEnabled(false);
        if (confirmRdvButton != null) confirmRdvButton.setEnabled(false);
        if (cancelRdvButton != null) cancelRdvButton.setEnabled(false);
        if (absentRdvButton != null) absentRdvButton.setEnabled(false);
        if (arrivalRdvButton != null) arrivalRdvButton.setEnabled(false);
        if (startRdvButton != null) startRdvButton.setEnabled(false);
        if (finishRdvButton != null) finishRdvButton.setEnabled(false);
        if (selected < 0) return;

        int row = agendaTable.convertRowIndexToModel(selected);
        String status = String.valueOf(agendaModel.getValueAt(row, 7));
        LocalDateTime end = selectedAgendaEnd(row);
        boolean pending = status.equals("PLANIFIE") || status.equals("CONFIRME");
        boolean today = end.toLocalDate().equals(LocalDate.now());
        if (editRdvButton != null) editRdvButton.setEnabled(canManageAppointments && pending);
        if (confirmRdvButton != null) confirmRdvButton.setEnabled(canManageAppointments && status.equals("PLANIFIE"));
        if (cancelRdvButton != null) cancelRdvButton.setEnabled(canManageAppointments && (pending || status.equals("ARRIVE")));
        if (absentRdvButton != null) absentRdvButton.setEnabled(canManageAppointments && pending && !LocalDateTime.now().isBefore(end));
        if (arrivalRdvButton != null) arrivalRdvButton.setEnabled(canManageAppointments && pending && today);
        if (startRdvButton != null) startRdvButton.setEnabled(canManageAppointments && status.equals("ARRIVE") && today);
        if (finishRdvButton != null) finishRdvButton.setEnabled(canManageAppointments && status.equals("EN_COURS"));
    }

    private LocalDateTime selectedAgendaEnd(int modelRow) {
        Object dateValue = agendaModel.getValueAt(modelRow, 3);
        Object timeValue = agendaModel.getValueAt(modelRow, 5);
        LocalDate date = dateValue instanceof LocalDate value ? value : LocalDate.parse(dateValue.toString());
        LocalTime time = timeValue instanceof LocalTime value ? value : LocalTime.parse(timeValue.toString());
        return date.atTime(time);
    }

    private void updateQueueActionButtons() {
        int selected = queueTable == null ? -1 : queueTable.getSelectedRow();
        if (startQueueButton != null) startQueueButton.setEnabled(false);
        if (selected < 0) return;

        int row = queueTable.convertRowIndexToModel(selected);
        String status = String.valueOf(queueModel.getValueAt(row, 6));
        Object startValue = queueModel.getValueAt(row, 4);
        LocalDateTime scheduled = startValue instanceof LocalDateTime value
                ? value
                : LocalDateTime.parse(startValue.toString().replace(' ', 'T'));
        boolean today = scheduled.toLocalDate().equals(LocalDate.now());
        if (startQueueButton != null) startQueueButton.setEnabled((isSecretary() || isDoctor())
                && status.equals("ARRIVE") && today);
    }

    private boolean isSecretary() {
        return principal != null && (principal.role() == RoleType.SECRETAIRE
                || principal.roles() != null && principal.roles().contains(RoleType.SECRETAIRE));
    }

    private boolean isDoctor() {
        return principal != null && (principal.role() == RoleType.MEDECIN
                || principal.roles() != null && principal.roles().contains(RoleType.MEDECIN));
    }

    private void cancelSelectedAppointment() {
        int selected = agendaTable.getSelectedRow();
        if (selected < 0) {
            Alert.error(this, "Sélectionnez un rendez-vous à annuler.");
            return;
        }
        int row = agendaTable.convertRowIndexToModel(selected);
        String patient = String.valueOf(agendaModel.getValueAt(row, 1));
        String date = String.valueOf(agendaModel.getValueAt(row, 3));
        String time = String.valueOf(agendaModel.getValueAt(row, 4));
        if (Alert.confirm(this, "Annuler le rendez-vous de " + patient + " du " + date + " à " + time + " ?")) {
            changeStatus(Long.parseLong(String.valueOf(agendaModel.getValueAt(row, 0))), "ANNULE");
        }
    }

    private JPanel buildAbsences() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setBackground(Theme.SURFACE);
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshAbsences());
        JButton add = Theme.primaryButton("Ajouter"); add.addActionListener(e -> editAbsence(0));
        editAbsenceButton = Theme.secondaryButton("Modifier"); editAbsenceButton.setEnabled(false); editAbsenceButton.addActionListener(e -> editSelectedAbsence());
        deactivateAbsenceButton = Theme.secondaryButton("Désactiver"); deactivateAbsenceButton.setEnabled(false); deactivateAbsenceButton.addActionListener(e -> deleteSelectedAbsence());
        affectedAppointmentsButton = Theme.secondaryButton("RDV concernés"); affectedAppointmentsButton.setEnabled(false); affectedAppointmentsButton.addActionListener(e -> showSelectedAffectedAppointments());
        actions.add(refresh); actions.add(add); actions.add(editAbsenceButton); actions.add(deactivateAbsenceButton); actions.add(affectedAppointmentsButton); panel.add(actions, BorderLayout.NORTH);
        absenceModel = model("ID", "Début", "Fin", "Motif", "Actif"); absenceTable = new JTable(absenceModel); absenceTable.setDefaultEditor(Object.class, null); absenceTable.setAutoCreateRowSorter(true);
        absenceTable.getSelectionModel().addListSelectionListener(e -> { if(!e.getValueIsAdjusting())updateAbsenceActionButtons(); });
        panel.add(new JScrollPane(absenceTable), BorderLayout.CENTER);
        refreshAbsences(); return panel;
    }

    private DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0);
    }

    private static final class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, statusLabel(String.valueOf(value)), selected, focused, row, column);
            if (!selected) {
                setBackground(statusColor(String.valueOf(value)));
                setForeground(new Color(35, 45, 55));
            }
            setHorizontalAlignment(SwingConstants.CENTER);
            setOpaque(true);
            return this;
        }
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "PLANIFIE" -> "En attente";
            case "CONFIRME" -> "Confirmé";
            case "ARRIVE" -> "Arrivé";
            case "EN_COURS" -> "En consultation";
            case "TERMINE" -> "Terminé";
            case "ANNULE" -> "Annulé";
            case "ABSENT" -> "Absent";
            default -> status;
        };
    }

    private static Color statusColor(String status) {
        return switch (status) {
            case "PLANIFIE" -> new Color(255, 244, 204);
            case "CONFIRME" -> new Color(218, 235, 255);
            case "ARRIVE" -> new Color(212, 245, 224);
            case "EN_COURS" -> new Color(207, 239, 238);
            case "TERMINE" -> new Color(230, 233, 237);
            case "ANNULE" -> new Color(255, 222, 222);
            case "ABSENT" -> new Color(255, 232, 204);
            default -> Color.WHITE;
        };
    }

    private void loadDoctors(JComboBox<String> combo) {
        try {
            for (DoctorAgendaOptionDto doctor : agendaController.activeDoctors()) {
                combo.addItem(doctor.id() + " — " + doctor.prenom() + " " + doctor.nom());
            }
        } catch (RuntimeException ex) { showError("Chargement des médecins impossible", ex); }
    }

    private void refreshAgenda() {
        if (agendaModel == null) return;
        agendaModel.setRowCount(0);
        try {
            LocalDate date = LocalDate.parse(dateFilter.getText().trim());
            LocalDate rangeStart;
            LocalDate rangeEnd;
            switch ((String) periodFilter.getSelectedItem()) {
                case "Semaine" -> {
                    rangeStart = date.with(java.time.DayOfWeek.MONDAY);
                    rangeEnd = rangeStart.plusWeeks(1);
                }
                case "Mois" -> {
                    rangeStart = date.withDayOfMonth(1);
                    rangeEnd = rangeStart.plusMonths(1);
                }
                default -> {
                    rangeStart = date;
                    rangeEnd = date.plusDays(1);
                }
            }
            String doctor = selectedId(doctorFilter);
            String statusCode = selectedStatusCode();
            StatutRdv status = statusCode == null ? null : StatutRdv.valueOf(statusCode);
            Long doctorId = doctor == null ? null : Long.parseLong(doctor);
            List<AgendaEntryDto> entries=agendaController.search(
                    rangeStart.atStartOfDay(),rangeEnd.atStartOfDay(),doctorId,status,patientSearchField.getText());
            for(AgendaEntryDto entry:entries){
                agendaModel.addRow(new Object[]{entry.id(),entry.patientPrenom()+" "+entry.patientNom(),
                        entry.medecinPrenom()+" "+entry.medecinNom(),entry.debut().toLocalDate(),
                        entry.debut().toLocalTime(),entry.fin().toLocalTime(),entry.motif(),entry.statut().name()});
            }
            updateAgendaActionButtons();
        } catch (DateTimeParseException ex) { Alert.error(this, "La date doit être au format AAAA-MM-JJ."); }
        catch (Exception ex) { showError("Chargement de l'agenda impossible", ex); }
    }

    private String selectedStatusCode() {
        return switch ((String) statusFilter.getSelectedItem()) {
            case "En attente" -> "PLANIFIE";
            case "Confirmé" -> "CONFIRME";
            case "Arrivé" -> "ARRIVE";
            case "En consultation" -> "EN_COURS";
            case "Terminé" -> "TERMINE";
            case "Annulé" -> "ANNULE";
            case "Absent" -> "ABSENT";
            default -> null;
        };
    }

    private void refreshQueue() {
        if (queueModel == null) return;
        queueModel.setRowCount(0);
        try {
            LocalDate date = LocalDate.parse(dateFilter.getText().trim());
            String selectedDoctor = selectedId(doctorFilter);
            Long doctorId=selectedDoctor==null?null:Long.parseLong(selectedDoctor);
            List<AgendaEntryDto> entries=agendaController.queueEntries(date.atStartOfDay(),date.plusDays(1).atStartOfDay(),doctorId);
            int position=1;
            for(AgendaEntryDto entry:entries){
                queueModel.addRow(new Object[]{position++,entry.id(),entry.patientPrenom()+" "+entry.patientNom(),
                        entry.medecinPrenom()+" "+entry.medecinNom(),entry.debut(),
                        entry.arriveeAt()==null?"":entry.arriveeAt(),entry.statut().name()});
            }
            updateQueueActionButtons();
        } catch(DateTimeParseException ex) {
            Alert.error(this,"La date doit être au format AAAA-MM-JJ.");
        } catch(Exception ex) {
            showError("Chargement de la file impossible",ex);
        }
    }

    private void refreshAgendaAndQueue() {
        refreshAgenda();
        refreshQueue();
    }

    private void refreshAbsences() {
        if(absenceModel==null)return; absenceModel.setRowCount(0);
        try {
            for (Indisponibilite item : agendaController.allUnavailabilities(principal.id())) {
                absenceModel.addRow(new Object[]{item.id(), item.debut(), item.fin(), item.motif(), item.actif()});
            }
        } catch (RuntimeException ex) {
            showError("Chargement des indisponibilités impossible", ex);
        }
        updateAbsenceActionButtons();
    }

    private void updateAbsenceActionButtons(){
        int selected=absenceTable==null?-1:absenceTable.getSelectedRow();
        boolean active=false;
        if(selected>=0){
            int row=absenceTable.convertRowIndexToModel(selected);
            active=Boolean.parseBoolean(String.valueOf(absenceModel.getValueAt(row,4)));
        }
        if(editAbsenceButton!=null)editAbsenceButton.setEnabled(isDoctor()&&active);
        if(deactivateAbsenceButton!=null)deactivateAbsenceButton.setEnabled(isDoctor()&&active);
        if(affectedAppointmentsButton!=null)affectedAppointmentsButton.setEnabled(isDoctor()&&selected>=0);
    }

    private void showSelectedAffectedAppointments(){
        int selected=absenceTable==null?-1:absenceTable.getSelectedRow();
        if(selected<0){Alert.error(this,"Sélectionnez une indisponibilité.");return;}
        int row=absenceTable.convertRowIndexToModel(selected);
        LocalDateTime start=LocalDateTime.parse(absenceModel.getValueAt(row,1).toString().replace(' ','T'));
        LocalDateTime end=LocalDateTime.parse(absenceModel.getValueAt(row,2).toString().replace(' ','T'));
        showAffectedAppointments(start,end);
    }

    private void showAffectedAppointments(LocalDateTime start,LocalDateTime end){
        try{
            List<AgendaEntryDto> appointments=agendaController.affectedAppointments(principal.id(),start,end);
            if(appointments.isEmpty()){
                Alert.info(this,"Aucun rendez-vous ne chevauche cette indisponibilité.");
                return;
            }
            DefaultTableModel affectedModel=model("ID","Patient","Début","Fin","Motif","Statut");
            for(AgendaEntryDto appointment:appointments){
                affectedModel.addRow(new Object[]{appointment.id(),appointment.patientPrenom()+" "+appointment.patientNom(),
                        appointment.debut(),appointment.fin(),appointment.motif(),appointment.statut().name()});
            }
            JTable affectedTable=new JTable(affectedModel);
            affectedTable.setAutoCreateRowSorter(true);
            affectedTable.setDefaultEditor(Object.class,null);
            affectedTable.getColumnModel().getColumn(5).setCellRenderer(new StatusCellRenderer());
            int choice=JOptionPane.showOptionDialog(this,new JScrollPane(affectedTable),"Rendez-vous concernés",
                    JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,
                    new Object[]{"Déplacer le rendez-vous","Fermer"},"Fermer");
            if(choice==0){
                int selected=affectedTable.getSelectedRow();
                if(selected<0){Alert.error(this,"Sélectionnez un rendez-vous à déplacer.");return;}
                int row=affectedTable.convertRowIndexToModel(selected);
                String status=String.valueOf(affectedModel.getValueAt(row,5));
                if(!status.equals("PLANIFIE")&&!status.equals("CONFIRME")){
                    Alert.error(this,"Seuls les rendez-vous en attente ou confirmés peuvent être déplacés.");
                    return;
                }
                editAppointment(Long.parseLong(affectedModel.getValueAt(row,0).toString()));
            }
        }catch(RuntimeException ex){showError("Lecture des rendez-vous concernés impossible",ex);}
    }

    private void editAppointment(long id) {
        if(!isSecretary()&&!isDoctor())return;
        JComboBox<String> patients=new JComboBox<>(); JComboBox<String> doctors=new JComboBox<>();
        try {
            int page=0;
            long pages;
            do {
                var result=patientController.search(null,false,page,200,PatientSortField.NOM,SortDirection.ASC);
                for(PatientSummaryDto patient:result.elements())patients.addItem(patient.id()+" — "+patient.prenom()+" "+patient.nom());
                pages=result.totalPages();
                page++;
            } while(page<pages);
        } catch(RuntimeException ex){showError("Chargement des patients actifs impossible",ex);return;}
        loadDoctors(doctors);
        if (patients.getItemCount() == 0) {
            Alert.error(this, "Aucun patient actif avec dossier médical n'est disponible.");
            return;
        }
        if (doctors.getItemCount() == 0) {
            Alert.error(this, "Aucun médecin actif n'est disponible.");
            return;
        }
        LocalDateTime suggestedStart = LocalDateTime.now().plusMinutes(30).withSecond(0).withNano(0);
        JTextField date=new JTextField(suggestedStart.toLocalDate().toString());
        JTextField start=new JTextField(suggestedStart.toLocalTime().toString());
        JTextField end=new JTextField(suggestedStart.plusMinutes(30).toLocalTime().toString());
        JTextField reason=new JTextField();
        Object[] form={"Patient (dossier médical existant)",patients,"Médecin",doctors,"Date (AAAA-MM-JJ)",date,"Début (HH:MM)",start,"Fin (HH:MM)",end,"Motif",reason};
        if(id!=0){
            try {
                AgendaEntryDto appointment=agendaController.appointment(id);
                String currentStatus=appointment.statut().name();
                if(!currentStatus.equals("PLANIFIE")&&!currentStatus.equals("CONFIRME")){
                    Alert.error(this,"Seuls les rendez-vous en attente ou confirmés peuvent être modifiés.");
                    return;
                }
                if(!selectComboId(patients,appointment.patientId())||!selectComboId(doctors,appointment.medecinId())){Alert.error(this,"Le patient est archivé ou le médecin est inactif; ce rendez-vous ne peut pas être modifié avec les sélections disponibles.");return;}
                LocalDateTime a=appointment.debut(),b=appointment.fin();
                date.setText(a.toLocalDate().toString());start.setText(a.toLocalTime().toString());end.setText(b.toLocalTime().toString());reason.setText(appointment.motif()==null?"":appointment.motif());
            }catch(RuntimeException ex){showError("Lecture du rendez-vous impossible",ex);return;}
        }
        while(true){
            if(JOptionPane.showConfirmDialog(this,form,id==0?"Nouveau rendez-vous":"Modifier le rendez-vous",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            try{
                long patient=parseComboId(patients),doctor=parseComboId(doctors);
                if(patient<=0||doctor<=0)throw new IllegalArgumentException("Sélectionnez un patient et un médecin valides.");
                LocalDate day=LocalDate.parse(date.getText().trim());
                LocalTime t1=LocalTime.parse(start.getText().trim()),t2=LocalTime.parse(end.getText().trim());
                LocalDateTime from=day.atTime(t1),to=day.atTime(t2);
                if(!to.isAfter(from))throw new IllegalArgumentException("L'heure de fin doit être postérieure au début.");
                if(from.isBefore(LocalDateTime.now()))throw new IllegalArgumentException("Le rendez-vous doit être planifié à une date et une heure futures.");
                String motif=reason.getText()==null?"":reason.getText().trim();
                if(motif.length()>500)throw new IllegalArgumentException("Le motif ne peut pas dépasser 500 caractères.");
                long dossier=agendaController.activeDossierIdForPatient(patient);
                if(dossier==0)throw new IllegalArgumentException("Ce patient ne possède pas de dossier médical.");
                RdvRequest request=new RdvRequest(dossier,doctor,from,to,motif);
                if(id==0)agendaController.create(request);
                else agendaController.move(id,request);
                dateFilter.setText(day.toString());
                periodFilter.setSelectedItem("Jour");
                selectComboId(doctorFilter,doctor);
                statusFilter.setSelectedItem("Tous");
                patientSearchField.setText("");
                refreshAgendaAndQueue();
                return;
            }catch(DateTimeParseException ex){
                Alert.error(this,"Date ou heure invalide. Utilisez AAAA-MM-JJ et HH:MM.");
                if(!Alert.confirm(this,"Voulez-vous corriger la date ou l'horaire ?"))return;
            }catch(IllegalArgumentException ex){
                String message=ex.getMessage()==null?"Données du rendez-vous invalides.":ex.getMessage();
                Alert.error(this,message);
                if(message.contains("déjà réservé")||message.contains("déjà un rendez-vous")||message.contains("indisponible")){
                    if(Alert.confirm(this,"Voulez-vous choisir un autre créneau ?"))continue;
                }
                return;
            }catch(Exception ex){
                String message=ex.getMessage()==null?"Enregistrement impossible":ex.getMessage();
                Alert.error(this,message);
                if(message.contains("déjà réservé")||message.contains("déjà un rendez-vous")||message.contains("indisponible")){
                    if(Alert.confirm(this,"Voulez-vous choisir un autre créneau ?"))continue;
                }
                return;
            }
        }
    }

    private void editSelectedAppointment(){int row=agendaTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un rendez-vous.");return;}editAppointment(Long.parseLong(agendaModel.getValueAt(agendaTable.convertRowIndexToModel(row),0).toString()));}
    private void changeSelectedStatus(String target){int row=agendaTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un rendez-vous.");return;}changeStatus(Long.parseLong(agendaModel.getValueAt(agendaTable.convertRowIndexToModel(row),0).toString()),target);}
    private void queueTransition(String target){int row=queueTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un patient.");return;}changeStatus(Long.parseLong(queueModel.getValueAt(queueTable.convertRowIndexToModel(row),1).toString()),target);}

    private void changeStatus(long id,String target){
        if(!canUseAgenda())return;
        try {
            agendaController.setStatus(id, StatutRdv.valueOf(target));
            boolean statusFilterReset = !"Tous".equals(statusFilter.getSelectedItem());
            statusFilter.setSelectedItem("Tous");
            if (!statusFilterReset) refreshAgendaAndQueue();
        } catch (Exception ex) {
            Alert.error(this, ex.getMessage() == null ? "Changement de statut impossible" : ex.getMessage());
        }
    }

    private void editAbsence(long id){
        if(!isDoctor()||!canUseAgenda())return;
        JTextField start=new JTextField(LocalDateTime.now().withSecond(0).withNano(0).toString());
        JTextField end=new JTextField(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0).toString());
        JTextField reason=new JTextField();
        if(id!=0){
            try {
                Indisponibilite existing=agendaController.unavailability(id,principal.id());
                if(!existing.actif()){Alert.error(this,"Une indisponibilité inactive ne peut pas être modifiée.");return;}
                start.setText(existing.debut().toString());end.setText(existing.fin().toString());reason.setText(existing.motif()==null?"":existing.motif());
            } catch(RuntimeException ex){showError("Lecture impossible",ex);return;}
        }
        Object[] form={"Début (AAAA-MM-JJTHH:MM)",start,"Fin (AAAA-MM-JJTHH:MM)",end,"Motif",reason};
        if(JOptionPane.showConfirmDialog(this,form,id==0?"Ajouter indisponibilité":"Modifier indisponibilité",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{
            LocalDateTime a=LocalDateTime.parse(start.getText().trim()),b=LocalDateTime.parse(end.getText().trim());
            if(!b.isAfter(a))throw new IllegalArgumentException("La fin doit être après le début.");
            IndisponibiliteRequest request=new IndisponibiliteRequest(principal.id(),a,b,reason.getText().trim());
            if(id==0)agendaController.addUnavailability(request);
            else agendaController.updateUnavailability(id,request);
            refreshAbsences();
        }catch(DateTimeParseException ex){Alert.error(this,"Date invalide. Utilisez le format AAAA-MM-JJTHH:MM.");}
        catch(Exception ex){
            String message=ex.getMessage()==null?"Enregistrement impossible":ex.getMessage();
            Alert.error(this,message);
            if(message.contains("Des rendez-vous actifs occupent ce créneau.")){
                try{
                    showAffectedAppointments(LocalDateTime.parse(start.getText().trim()),LocalDateTime.parse(end.getText().trim()));
                }catch(RuntimeException ignored){ }
            }
        }
    }

    private void editSelectedAbsence(){int row=absenceTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez une indisponibilité.");return;}editAbsence(Long.parseLong(absenceModel.getValueAt(absenceTable.convertRowIndexToModel(row),0).toString()));}
    private void deleteSelectedAbsence(){
        if(!isDoctor()||!canUseAgenda())return;
        int row=absenceTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez une indisponibilité.");return;}
        long id=Long.parseLong(absenceModel.getValueAt(absenceTable.convertRowIndexToModel(row),0).toString());
        if(!Alert.confirm(this,"Désactiver cette indisponibilité ?"))return;
        try{
            agendaController.cancelUnavailability(id,principal.id());
            refreshAbsences();
        }catch(Exception ex){Alert.error(this,ex.getMessage()==null?"Désactivation impossible":ex.getMessage());}
    }

    private String selectedId(JComboBox<String> combo){if(isDoctor()&&!isSecretary())return null;String value=(String)combo.getSelectedItem();return value==null||value.startsWith("Tous")?null:value.substring(0,value.indexOf(' '));}
    private long parseComboId(JComboBox<String> combo){String value=(String)combo.getSelectedItem();if(value==null)throw new IllegalArgumentException("Une sélection est obligatoire.");return Long.parseLong(value.substring(0,value.indexOf(' ')));}
    private boolean selectComboId(JComboBox<String> combo,long id){for(int i=0;i<combo.getItemCount();i++)if(combo.getItemAt(i).startsWith(id+" ")){combo.setSelectedIndex(i);return true;}return false;}
    private void showError(String message,Exception ex){Alert.error(this,message+": "+(ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage()));}
    private void addActionIf(String privilege, String label, Runnable action, JPanel target) {
        if (!SessionManager.hasPrivilege(privilege)) return;
        JButton button = Theme.secondaryButton(label);
        button.addActionListener(e -> action.run());
        target.add(button);
    }

    private String roleNames() {
        return principal.roles() == null || principal.roles().isEmpty()
                ? String.valueOf(principal.role())
                : String.join(", ", principal.roles().stream().map(Enum::name).toList());
    }

    @Override public void dispose() {
        SessionManager.removeLogoutListener(logoutListener);
        for (Window child : getOwnedWindows()) child.dispose();
        super.dispose();
    }

    private void onSessionInvalidated() {
        Runnable closeProtectedUi = () -> {
            dispose();
            loginController.prepareForLogout();
            loginController.showLoginView();
        };
        if (SwingUtilities.isEventDispatchThread()) closeProtectedUi.run();
        else SwingUtilities.invokeLater(closeProtectedUi);
    }
}
