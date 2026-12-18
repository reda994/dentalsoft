package ma.dentalsoft.ui.modules.dashboard.view;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.view.PatientManagementPanel;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.authentication.view.UserProfileDialog;
import ma.dentalsoft.ui.modules.clinical.ClinicalLauncher;
import ma.dentalsoft.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalsoft.ui.modules.agenda.view.AgendaView;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;
import ma.dentalsoft.ui.modules.administration.view.AdministrationDialogs;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MainWorkspaceFrame extends JFrame {
    private final AuthService authService;
    private final LoginController loginController;
    private final Connection connection;
    private final JdbcTransactionManager transactionManager;
    private UserPrincipal principal;
    private JButton userProfileBtn;
    private final PatientController patientController;
    private final Runnable logoutListener = this::onSessionInvalidated;
    private JTable agendaTable;
    private JTable queueTable;
    private JTable absenceTable;
    private DefaultTableModel agendaModel;
    private DefaultTableModel queueModel;
    private DefaultTableModel absenceModel;
    private JTextField dateFilter;
    private JComboBox<String> doctorFilter;
    private JComboBox<String> statusFilter;
    private JButton editRdvButton;
    private JButton confirmRdvButton;
    private JButton cancelRdvButton;
    private JButton absentRdvButton;
    private JButton arrivalRdvButton;
    private JButton startRdvButton;
    private JButton finishRdvButton;
    private JButton arrivalQueueButton;
    private JButton startQueueButton;

    public MainWorkspaceFrame(UserPrincipal principal, AuthService authService, LoginController loginController, PatientController patientController) {
        this.principal = principal;
        this.authService = authService;
        this.loginController = loginController;
        this.patientController = patientController;
        this.connection = ApplicationContext.getInstance().getBean(Connection.class);
        this.transactionManager = ApplicationContext.getInstance().getBean(JdbcTransactionManager.class);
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
        addActionIf("BILLING_READ", "Finances", () -> AdministrationDialogs.report(this), rightPanel);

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
        if (principal.role() == RoleType.MEDECIN && principal.privileges() != null
                && principal.privileges().contains("CLINICAL_WRITE")) {
            JButton clinicalButton = Theme.secondaryButton("Module clinique");
            clinicalButton.addActionListener(e -> ClinicalLauncher.open(principal));
            rightPanel.add(clinicalButton);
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
        return principal != null && principal.role() != RoleType.ADMIN
                && (principal.role() == RoleType.MEDECIN || principal.role() == RoleType.SECRETAIRE)
                && principal.privileges() != null && principal.privileges().contains("AGENDA_MANAGE")
                && connection != null && transactionManager != null;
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
        AgendaController agendaController = ApplicationContext.getInstance().getBean(AgendaController.class);
        if (agendaController != null) tabs.addTab("Agenda", new AgendaView(agendaController, principal));
        tabs.addTab("Gestion RDV", buildAgenda());
        tabs.addTab("File d'attente", buildQueue());
        if (principal.role() == RoleType.MEDECIN) tabs.addTab("Mes indisponibilités", buildAbsences());
        if (SessionManager.hasPrivilege("PATIENT_READ")) {
            tabs.addTab("Gestion des patients", new PatientManagementPanel(patientController));
        }
        return tabs;
    }

    private JPanel buildAgenda() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT)); filters.setBackground(Theme.SURFACE);
        dateFilter = new JTextField(LocalDate.now().toString(), 10);
        doctorFilter = new JComboBox<>(); statusFilter = new JComboBox<>(new String[]{"Tous", "PLANIFIE", "CONFIRME", "ARRIVE", "EN_COURS", "TERMINE", "ANNULE", "ABSENT"});
        if (principal.role() == RoleType.MEDECIN) doctorFilter.addItem(principal.id() + " — Mon agenda");
        else { doctorFilter.addItem("Tous les médecins"); loadDoctors(doctorFilter); }
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshAgenda());
        JButton add = Theme.primaryButton("Ajouter"); add.setEnabled(principal.role() == RoleType.SECRETAIRE); add.addActionListener(e -> editAppointment(0));
        editRdvButton = Theme.secondaryButton("Modifier"); editRdvButton.setEnabled(false); editRdvButton.addActionListener(e -> editSelectedAppointment());
        confirmRdvButton = Theme.secondaryButton("Confirmer"); confirmRdvButton.setEnabled(false); confirmRdvButton.addActionListener(e -> changeSelectedStatus("CONFIRME"));
        cancelRdvButton = Theme.secondaryButton("Annuler"); cancelRdvButton.setEnabled(false); cancelRdvButton.addActionListener(e -> changeSelectedStatus("ANNULE"));
        absentRdvButton = Theme.secondaryButton("Marquer absent"); absentRdvButton.setEnabled(false); absentRdvButton.addActionListener(e -> changeSelectedStatus("ABSENT"));
        arrivalRdvButton = Theme.secondaryButton("Enregistrer l'arrivée"); arrivalRdvButton.setEnabled(false); arrivalRdvButton.addActionListener(e -> changeSelectedStatus("ARRIVE"));
        startRdvButton = Theme.secondaryButton("Démarrer consultation"); startRdvButton.setEnabled(false); startRdvButton.addActionListener(e -> changeSelectedStatus("EN_COURS"));
        finishRdvButton = Theme.secondaryButton("Terminer consultation"); finishRdvButton.setEnabled(false); finishRdvButton.addActionListener(e -> changeSelectedStatus("TERMINE"));
        filters.add(new JLabel("Date (AAAA-MM-JJ)")); filters.add(dateFilter); filters.add(new JLabel("Médecin")); filters.add(doctorFilter); filters.add(new JLabel("Statut")); filters.add(statusFilter);
        for (JButton b : new JButton[]{refresh, add, editRdvButton, confirmRdvButton, cancelRdvButton, arrivalRdvButton, absentRdvButton, startRdvButton, finishRdvButton}) filters.add(b);
        panel.add(filters, BorderLayout.NORTH);
        agendaModel = model("ID", "Patient", "Médecin", "Date", "Début", "Fin", "Motif", "Statut"); agendaTable = new JTable(agendaModel); agendaTable.setDefaultEditor(Object.class, null); agendaTable.setAutoCreateRowSorter(true);
        agendaTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateAgendaActionButtons();
        });
        panel.add(new JScrollPane(agendaTable), BorderLayout.CENTER);
        dateFilter.addActionListener(e -> refreshAgenda()); doctorFilter.addActionListener(e -> refreshAgenda()); statusFilter.addActionListener(e -> refreshAgenda());
        refreshAgenda();
        return panel;
    }

    private JPanel buildQueue() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setBackground(Theme.SURFACE);
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshQueue());
        arrivalQueueButton = Theme.primaryButton("Enregistrer l'arrivée"); arrivalQueueButton.setEnabled(false); arrivalQueueButton.addActionListener(e -> queueTransition("ARRIVE"));
        startQueueButton = Theme.secondaryButton("Démarrer consultation"); startQueueButton.setEnabled(false); startQueueButton.addActionListener(e -> queueTransition("EN_COURS"));
        actions.add(refresh); actions.add(arrivalQueueButton); actions.add(startQueueButton); panel.add(actions, BorderLayout.NORTH);
        queueModel = model("ID", "Patient", "Médecin", "Début prévu", "Arrivée", "Statut"); queueTable = new JTable(queueModel); queueTable.setDefaultEditor(Object.class, null); queueTable.setAutoCreateRowSorter(true);
        queueTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateQueueActionButtons();
        });
        panel.add(new JScrollPane(queueTable), BorderLayout.CENTER);
        refreshQueue(); return panel;
    }

    private void updateAgendaActionButtons() {
        int selected = agendaTable == null ? -1 : agendaTable.getSelectedRow();
        boolean secretary = principal.role() == RoleType.SECRETAIRE;
        boolean doctor = principal.role() == RoleType.MEDECIN;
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
        if (editRdvButton != null) editRdvButton.setEnabled(secretary && pending);
        if (confirmRdvButton != null) confirmRdvButton.setEnabled(secretary && status.equals("PLANIFIE"));
        if (cancelRdvButton != null) cancelRdvButton.setEnabled(secretary && pending);
        if (absentRdvButton != null) absentRdvButton.setEnabled(secretary && pending && !LocalDateTime.now().isBefore(end));
        if (arrivalRdvButton != null) arrivalRdvButton.setEnabled(secretary && pending && today);
        if (startRdvButton != null) startRdvButton.setEnabled(doctor && status.equals("ARRIVE") && today);
        if (finishRdvButton != null) finishRdvButton.setEnabled(doctor && status.equals("EN_COURS"));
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
        if (arrivalQueueButton != null) arrivalQueueButton.setEnabled(false);
        if (startQueueButton != null) startQueueButton.setEnabled(false);
        if (selected < 0) return;

        int row = queueTable.convertRowIndexToModel(selected);
        String status = String.valueOf(queueModel.getValueAt(row, 5));
        Object startValue = queueModel.getValueAt(row, 3);
        LocalDateTime scheduled = startValue instanceof LocalDateTime value
                ? value
                : LocalDateTime.parse(startValue.toString().replace(' ', 'T'));
        boolean today = scheduled.toLocalDate().equals(LocalDate.now());
        boolean pending = status.equals("PLANIFIE") || status.equals("CONFIRME");
        if (arrivalQueueButton != null) {
            arrivalQueueButton.setEnabled(principal.role() == RoleType.SECRETAIRE && pending && today);
        }
        if (startQueueButton != null) {
            startQueueButton.setEnabled(principal.role() == RoleType.MEDECIN && status.equals("ARRIVE") && today);
        }
    }

    private JPanel buildAbsences() {
        JPanel panel = new JPanel(new BorderLayout(8, 8)); panel.setBorder(new EmptyBorder(12, 12, 12, 12)); panel.setBackground(Theme.BACKGROUND);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setBackground(Theme.SURFACE);
        JButton refresh = Theme.secondaryButton("Actualiser"); refresh.addActionListener(e -> refreshAbsences());
        JButton add = Theme.primaryButton("Ajouter"); add.addActionListener(e -> editAbsence(0));
        JButton edit = Theme.secondaryButton("Modifier"); edit.addActionListener(e -> editSelectedAbsence());
        JButton delete = Theme.secondaryButton("Supprimer"); delete.addActionListener(e -> deleteSelectedAbsence());
        actions.add(refresh); actions.add(add); actions.add(edit); actions.add(delete); panel.add(actions, BorderLayout.NORTH);
        absenceModel = model("ID", "Début", "Fin", "Motif", "Actif"); absenceTable = new JTable(absenceModel); absenceTable.setDefaultEditor(Object.class, null); absenceTable.setAutoCreateRowSorter(true); panel.add(new JScrollPane(absenceTable), BorderLayout.CENTER);
        refreshAbsences(); return panel;
    }

    private DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0);
    }

    private void loadDoctors(JComboBox<String> combo) {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connection, "SELECT u.id_utilisateur, u.nom, u.prenom FROM utilisateurs u JOIN medecins m ON m.id_utilisateur=u.id_utilisateur JOIN utilisateur_roles ur ON ur.id_utilisateur=u.id_utilisateur JOIN roles r ON r.id_role=ur.id_role WHERE r.type='MEDECIN' AND u.actif=TRUE ORDER BY u.nom,u.prenom", false); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) combo.addItem(rs.getLong(1) + " — " + rs.getString(3) + " " + rs.getString(2));
        } catch (SQLException ex) { showError("Chargement des médecins impossible", ex); }
    }

    private void refreshAgenda() {
        if (agendaModel == null) return;
        agendaModel.setRowCount(0);
        try {
            LocalDate date = LocalDate.parse(dateFilter.getText().trim());
            String doctor = selectedId(doctorFilter);
            String status = (String) statusFilter.getSelectedItem();
            String sql = "SELECT r.id_rdv,p.nom,p.prenom,u.prenom AS med_prenom,u.nom AS med_nom,r.debut,r.fin,r.motif,r.statut FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.debut>=? AND r.debut<?" + (principal.role() == RoleType.MEDECIN ? " AND r.id_medecin=?" : "") + (doctor == null ? "" : " AND r.id_medecin=?") + ("Tous".equals(status) ? "" : " AND r.statut=?") + " ORDER BY r.debut";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                int i=1; ps.setObject(i++, date.atStartOfDay()); ps.setObject(i++, date.plusDays(1).atStartOfDay());
                if (principal.role() == RoleType.MEDECIN) ps.setLong(i++, principal.id());
                if (doctor != null) ps.setLong(i++, Long.parseLong(doctor));
                if (!"Tous".equals(status)) ps.setString(i, status);
                try (ResultSet rs=ps.executeQuery()) { while(rs.next()) agendaModel.addRow(new Object[]{rs.getLong(1),rs.getString(3)+" "+rs.getString(2),rs.getString(4)+" "+rs.getString(5),rs.getTimestamp(6).toLocalDateTime().toLocalDate(),rs.getTimestamp(6).toLocalDateTime().toLocalTime(),rs.getTimestamp(7).toLocalDateTime().toLocalTime(),rs.getString(8),rs.getString(9)}); }
            }
        } catch (DateTimeParseException ex) { Alert.error(this, "La date doit être au format AAAA-MM-JJ."); }
        catch (Exception ex) { showError("Chargement de l'agenda impossible", ex); }
    }

    private void refreshQueue() {
        if (queueModel == null) return; queueModel.setRowCount(0);
        String sql="SELECT r.id_rdv,p.nom,p.prenom,u.prenom,u.nom,r.debut,r.arrivee_at,r.statut FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.statut IN ('PLANIFIE','CONFIRME','ARRIVE')"+(principal.role()==RoleType.MEDECIN?" AND r.id_medecin=?":"")+" ORDER BY CASE r.statut WHEN 'ARRIVE' THEN 0 ELSE 1 END,r.arrivee_at,r.debut";
        try (PreparedStatement ps=connection.prepareStatement(sql)) { if(principal.role()==RoleType.MEDECIN) ps.setLong(1,principal.id()); try(ResultSet rs=ps.executeQuery()){while(rs.next()) queueModel.addRow(new Object[]{rs.getLong(1),rs.getString(3)+" "+rs.getString(2),rs.getString(4)+" "+rs.getString(5),rs.getTimestamp(6).toLocalDateTime(),rs.getTimestamp(7)==null?"":rs.getTimestamp(7).toLocalDateTime(),rs.getString(8)});}} catch(SQLException ex){showError("Chargement de la file impossible",ex);}
    }

    private void refreshAbsences() {
        if(absenceModel==null)return; absenceModel.setRowCount(0);
        try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT id_indisponibilite,debut,fin,motif,actif FROM indisponibilites WHERE id_medecin=? ORDER BY debut",false,principal.id());ResultSet rs=ps.executeQuery()){while(rs.next())absenceModel.addRow(new Object[]{rs.getLong(1),rs.getTimestamp(2).toLocalDateTime(),rs.getTimestamp(3).toLocalDateTime(),rs.getString(4),rs.getBoolean(5)});}catch(SQLException ex){showError("Chargement des indisponibilités impossible",ex);}
    }

    private void editAppointment(long id) {
        if(principal.role()!=RoleType.SECRETAIRE)return;
        JComboBox<String> patients=new JComboBox<>(); JComboBox<String> doctors=new JComboBox<>();
        try(PreparedStatement ps=connection.prepareStatement("SELECT p.id_patient,p.prenom,p.nom FROM patients p JOIN dossiers_medicaux d ON d.id_patient=p.id_patient WHERE p.archive=FALSE ORDER BY p.nom,p.prenom");ResultSet rs=ps.executeQuery()){while(rs.next())patients.addItem(rs.getLong(1)+" — "+rs.getString(2)+" "+rs.getString(3));}catch(SQLException ex){showError("Chargement des patients impossible",ex);return;}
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
        if(id!=0){try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT d.id_patient,r.id_medecin,r.debut,r.fin,r.motif FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier WHERE r.id_rdv=?",false,id);ResultSet rs=ps.executeQuery()){if(!rs.next())return;if(!selectComboId(patients,rs.getLong(1))||!selectComboId(doctors,rs.getLong(2))){Alert.error(this,"Le patient est archivé ou le médecin est inactif; ce rendez-vous ne peut pas être modifié avec les sélections disponibles.");return;}LocalDateTime a=rs.getTimestamp(3).toLocalDateTime(),b=rs.getTimestamp(4).toLocalDateTime();date.setText(a.toLocalDate().toString());start.setText(a.toLocalTime().toString());end.setText(b.toLocalTime().toString());reason.setText(rs.getString(5));}catch(SQLException ex){showError("Lecture du rendez-vous impossible",ex);return;}}
        if(JOptionPane.showConfirmDialog(this,form,id==0?"Nouveau rendez-vous":"Modifier le rendez-vous",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{
            long patient=parseComboId(patients),doctor=parseComboId(doctors);
            if (patient <= 0 || doctor <= 0) throw new IllegalArgumentException("Sélectionnez un patient et un médecin valides.");
            LocalDate day=LocalDate.parse(date.getText().trim());
            LocalTime t1=LocalTime.parse(start.getText().trim()),t2=LocalTime.parse(end.getText().trim());
            LocalDateTime from=day.atTime(t1),to=day.atTime(t2);
            if(!to.isAfter(from))throw new IllegalArgumentException("L'heure de fin doit être postérieure au début.");
            if(from.isBefore(LocalDateTime.now()))throw new IllegalArgumentException("Le rendez-vous doit être planifié à une date et une heure futures.");
            String motif = reason.getText() == null ? "" : reason.getText().trim();
            if(motif.length()>500)throw new IllegalArgumentException("Le motif ne peut pas dépasser 500 caractères.");
            transactionManager.execute(()->{
                validateDoctor(doctor);
                long dossier=findPatientDossier(patient);
                if(dossier==0)throw new IllegalArgumentException("Ce patient ne possède pas de dossier médical. La relation rdv exige un id_dossier; aucun dossier ne sera créé automatiquement.");
                validateNoConflict(doctor,patient,from,to,id);
                String sql=id==0?"INSERT INTO rdv(id_dossier,id_medecin,debut,fin,motif,statut) VALUES(?,?,?,?,?,'PLANIFIE')":"UPDATE rdv SET id_dossier=?,id_medecin=?,debut=?,fin=?,motif=? WHERE id_rdv=? AND statut IN ('PLANIFIE','CONFIRME')";
                try(PreparedStatement ps=connection.prepareStatement(sql)){
                    ps.setLong(1,dossier);ps.setLong(2,doctor);ps.setObject(3,from);ps.setObject(4,to);ps.setString(5,motif);if(id!=0)ps.setLong(6,id);
                    if(ps.executeUpdate()==0)throw new IllegalArgumentException("Rendez-vous introuvable ou non modifiable.");
                }
                return null;
            });
            refreshAgenda();refreshQueue();
        }catch(DateTimeParseException ex){
            Alert.error(this, "Date invalide : utilisez AAAA-MM-JJ et une heure au format HH:MM.");
        }catch(Exception ex){Alert.error(this,ex.getMessage()==null?"Enregistrement impossible":ex.getMessage());}
    }

    private void validateDoctor(long doctor)throws SQLException{
        try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT 1 FROM utilisateurs u JOIN medecins m ON m.id_utilisateur=u.id_utilisateur JOIN utilisateur_roles ur ON ur.id_utilisateur=u.id_utilisateur JOIN roles ro ON ro.id_role=ur.id_role WHERE u.id_utilisateur=? AND u.actif=TRUE AND ro.type='MEDECIN' FOR UPDATE",false,doctor);ResultSet rs=ps.executeQuery()){if(!rs.next())throw new IllegalArgumentException("Médecin inexistant, inactif ou sans rôle MEDECIN.");}
    }

    private long findPatientDossier(long patient)throws SQLException{
        try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT d.id_dossier FROM dossiers_medicaux d JOIN patients p ON p.id_patient=d.id_patient WHERE p.id_patient=? AND p.archive=FALSE FOR UPDATE",false,patient);ResultSet rs=ps.executeQuery()){return rs.next()?rs.getLong(1):0;}
    }

    private void validateNoConflict(long doctor,long patient,LocalDateTime from,LocalDateTime to,long excluding)throws SQLException{
        String exclusion=excluding==0?"":" AND r.id_rdv<>?";
        String active="r.statut IN ('PLANIFIE','CONFIRME','ARRIVE','EN_COURS')";
        try(PreparedStatement ps=connection.prepareStatement("SELECT COUNT(*) FROM rdv r WHERE r.id_medecin=? AND "+active+" AND r.debut<? AND r.fin>?"+exclusion)){
            ps.setLong(1,doctor);ps.setObject(2,to);ps.setObject(3,from);if(excluding!=0)ps.setLong(4,excluding);
            try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0)throw new IllegalArgumentException("Chevauchement avec un rendez-vous actif du médecin.");}
        }
        try(PreparedStatement ps=connection.prepareStatement("SELECT COUNT(*) FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier WHERE d.id_patient=? AND "+active+" AND r.debut<? AND r.fin>?"+exclusion)){
            ps.setLong(1,patient);ps.setObject(2,to);ps.setObject(3,from);if(excluding!=0)ps.setLong(4,excluding);
            try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0)throw new IllegalArgumentException("Le patient a déjà un rendez-vous actif sur cette période.");}
        }
        try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT COUNT(*) FROM indisponibilites WHERE id_medecin=? AND actif=TRUE AND debut<? AND fin>?",false,doctor,to,from);ResultSet rs=ps.executeQuery()){
            rs.next();if(rs.getInt(1)>0)throw new IllegalArgumentException("Le médecin est indisponible sur cette période.");
        }
    }

    private void editSelectedAppointment(){int row=agendaTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un rendez-vous.");return;}editAppointment(Long.parseLong(agendaModel.getValueAt(agendaTable.convertRowIndexToModel(row),0).toString()));}
    private void changeSelectedStatus(String target){int row=agendaTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un rendez-vous.");return;}changeStatus(Long.parseLong(agendaModel.getValueAt(agendaTable.convertRowIndexToModel(row),0).toString()),target);}
    private void queueTransition(String target){int row=queueTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez un patient.");return;}changeStatus(Long.parseLong(queueModel.getValueAt(queueTable.convertRowIndexToModel(row),0).toString()),target);}

    private void changeStatus(long id,String target){
        if(!canUseAgenda())return;
        try {
            transactionManager.execute(() -> {
                String current;
                long doctor;
                LocalDateTime scheduledAt;
                LocalDateTime endAt;
                try (PreparedStatement ps = JdbcUtil.prepareStatement(
                        connection,
                        "SELECT statut,id_medecin,debut,fin FROM rdv WHERE id_rdv=? FOR UPDATE",
                        false,
                        id
                ); ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Rendez-vous introuvable.");
                    current = rs.getString(1);
                    doctor = rs.getLong(2);
                    scheduledAt = rs.getTimestamp(3).toLocalDateTime();
                    endAt = rs.getTimestamp(4).toLocalDateTime();
                }

                // Une requête répétée (double clic ou rafraîchissement tardif) est idempotente.
                if (current.equals(target)) return null;
                if (principal.role() == RoleType.MEDECIN && doctor != principal.id()) {
                    throw new IllegalArgumentException("Vous ne pouvez gérer que vos rendez-vous.");
                }

                boolean allowed = switch (target) {
                    case "CONFIRME" -> principal.role() == RoleType.SECRETAIRE && current.equals("PLANIFIE");
                    case "ANNULE" -> principal.role() == RoleType.SECRETAIRE
                            && (current.equals("PLANIFIE") || current.equals("CONFIRME"));
                    case "ABSENT" -> principal.role() == RoleType.SECRETAIRE
                            && (current.equals("PLANIFIE") || current.equals("CONFIRME"))
                            && !LocalDateTime.now().isBefore(endAt);
                    case "ARRIVE" -> principal.role() == RoleType.SECRETAIRE
                            && (current.equals("PLANIFIE") || current.equals("CONFIRME"))
                            && scheduledAt.toLocalDate().equals(LocalDate.now());
                    case "EN_COURS" -> principal.role() == RoleType.MEDECIN
                            && current.equals("ARRIVE")
                            && scheduledAt.toLocalDate().equals(LocalDate.now());
                    case "TERMINE" -> principal.role() == RoleType.MEDECIN && current.equals("EN_COURS");
                    default -> false;
                };
                if (!allowed) {
                    throw new IllegalArgumentException(
                            "Transition de statut non autorisée : " + current + " → " + target + "."
                    );
                }

                String sql = target.equals("ARRIVE")
                        ? "UPDATE rdv SET statut=?,arrivee_at=NOW() WHERE id_rdv=? AND statut=?"
                        : "UPDATE rdv SET statut=? WHERE id_rdv=? AND statut=?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, target);
                    ps.setLong(2, id);
                    ps.setString(3, current);
                    if (ps.executeUpdate() == 0) {
                        throw new IllegalArgumentException(
                                "Le rendez-vous a changé entre-temps; actualisez puis réessayez."
                        );
                    }
                }
                return null;
            });
            refreshAgenda();
            refreshQueue();
        } catch (Exception ex) {
            Alert.error(this, ex.getMessage() == null ? "Changement de statut impossible" : ex.getMessage());
        }
    }

    private void editAbsence(long id){
        if(principal.role()!=RoleType.MEDECIN||!canUseAgenda())return;
        JTextField start=new JTextField(LocalDateTime.now().withSecond(0).withNano(0).toString());
        JTextField end=new JTextField(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0).toString());
        JTextField reason=new JTextField();
        if(id!=0){try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT debut,fin,motif FROM indisponibilites WHERE id_indisponibilite=? AND id_medecin=? AND actif=TRUE",false,id,principal.id());ResultSet rs=ps.executeQuery()){if(!rs.next())return;start.setText(rs.getTimestamp(1).toLocalDateTime().toString());end.setText(rs.getTimestamp(2).toLocalDateTime().toString());reason.setText(rs.getString(3));}catch(SQLException ex){showError("Lecture impossible",ex);return;}}
        Object[] form={"Début (AAAA-MM-JJTHH:MM)",start,"Fin (AAAA-MM-JJTHH:MM)",end,"Motif",reason};
        if(JOptionPane.showConfirmDialog(this,form,id==0?"Ajouter indisponibilité":"Modifier indisponibilité",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{
            LocalDateTime a=LocalDateTime.parse(start.getText().trim()),b=LocalDateTime.parse(end.getText().trim());
            if(!b.isAfter(a))throw new IllegalArgumentException("La fin doit être après le début.");
            transactionManager.execute(()->{
                validateDoctor(principal.id());
                try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"SELECT COUNT(*) FROM rdv WHERE id_medecin=? AND statut IN ('PLANIFIE','CONFIRME','ARRIVE','EN_COURS') AND debut<? AND fin>?",false,principal.id(),b,a);ResultSet rs=ps.executeQuery()){
                    rs.next();if(rs.getInt(1)>0)throw new IllegalArgumentException("Cette période chevauche un rendez-vous actif.");
                }
                String exclusion=id==0?"":" AND id_indisponibilite<>?";
                try(PreparedStatement ps=connection.prepareStatement("SELECT COUNT(*) FROM indisponibilites WHERE id_medecin=? AND actif=TRUE AND debut<? AND fin>?"+exclusion)){
                    ps.setLong(1,principal.id());ps.setObject(2,b);ps.setObject(3,a);if(id!=0)ps.setLong(4,id);
                    try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0)throw new IllegalArgumentException("Cette période chevauche une autre indisponibilité.");}
                }
                String sql=id==0?"INSERT INTO indisponibilites(id_medecin,debut,fin,motif,actif) VALUES(?,?,?,?,TRUE)":"UPDATE indisponibilites SET debut=?,fin=?,motif=? WHERE id_indisponibilite=? AND id_medecin=? AND actif=TRUE";
                try(PreparedStatement ps=connection.prepareStatement(sql)){
                    if(id==0){ps.setLong(1,principal.id());ps.setObject(2,a);ps.setObject(3,b);ps.setString(4,reason.getText().trim());}
                    else{ps.setObject(1,a);ps.setObject(2,b);ps.setString(3,reason.getText().trim());ps.setLong(4,id);ps.setLong(5,principal.id());}
                    if(ps.executeUpdate()==0&&id!=0)throw new IllegalArgumentException("Indisponibilité introuvable ou inactive.");
                }
                return null;
            });
            refreshAbsences();
        }catch(Exception ex){Alert.error(this,ex.getMessage()==null?"Enregistrement impossible":ex.getMessage());}
    }

    private void editSelectedAbsence(){int row=absenceTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez une indisponibilité.");return;}editAbsence(Long.parseLong(absenceModel.getValueAt(absenceTable.convertRowIndexToModel(row),0).toString()));}
    private void deleteSelectedAbsence(){
        if(principal.role()!=RoleType.MEDECIN||!canUseAgenda())return;
        int row=absenceTable.getSelectedRow();if(row<0){Alert.error(this,"Sélectionnez une indisponibilité.");return;}
        long id=Long.parseLong(absenceModel.getValueAt(absenceTable.convertRowIndexToModel(row),0).toString());
        if(!Alert.confirm(this,"Désactiver cette indisponibilité ?"))return;
        try{
            transactionManager.execute(()->{
                try(PreparedStatement ps=JdbcUtil.prepareStatement(connection,"UPDATE indisponibilites SET actif=FALSE WHERE id_indisponibilite=? AND id_medecin=? AND actif=TRUE",false,id,principal.id())){
                    if(ps.executeUpdate()==0)throw new IllegalArgumentException("Indisponibilité introuvable ou déjà inactive.");
                }
                return null;
            });
            refreshAbsences();
        }catch(Exception ex){Alert.error(this,ex.getMessage()==null?"Désactivation impossible":ex.getMessage());}
    }

    private String selectedId(JComboBox<String> combo){if(principal.role()==RoleType.MEDECIN)return null;String value=(String)combo.getSelectedItem();return value==null||value.startsWith("Tous")?null:value.substring(0,value.indexOf(' '));}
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
