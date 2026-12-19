package ma.dentalsoft.ui.modules.agenda.view;

import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/** Vue M3 de consultation de l'agenda et de la file d'attente. */
public final class AgendaView extends JPanel {
    private final AgendaController controller;
    private final UserPrincipal principal;
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField doctorField = new JTextField(8);
    private final DefaultTableModel agendaModel = model();
    private final DefaultTableModel queueModel = model();

    public AgendaView(AgendaController controller, UserPrincipal principal) {
        this.controller = Objects.requireNonNull(controller);
        this.principal = Objects.requireNonNull(principal);
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(Theme.BACKGROUND);
        add(buildFilters(), BorderLayout.NORTH);
        JTabbedPane tables = new JTabbedPane();
        tables.addTab("Rendez-vous du jour", new JScrollPane(table(agendaModel)));
        tables.addTab("File d'attente", new JScrollPane(table(queueModel)));
        add(tables, BorderLayout.CENTER);
        doctorField.setText(String.valueOf(principal.id()));
        doctorField.setEnabled(principal.role() == RoleType.SECRETAIRE);
        refresh();
    }

    private JPanel buildFilters() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.setBackground(Theme.SURFACE);
        filters.add(new JLabel("Date (AAAA-MM-JJ)"));
        filters.add(dateField);
        filters.add(new JLabel("ID médecin"));
        filters.add(doctorField);
        JButton refresh = Theme.primaryButton("Actualiser");
        refresh.addActionListener(event -> refresh());
        filters.add(refresh);
        dateField.addActionListener(event -> refresh());
        doctorField.addActionListener(event -> refresh());
        return filters;
    }

    private JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setDefaultEditor(Object.class, null);
        table.setAutoCreateRowSorter(true);
        return table;
    }

    private DefaultTableModel model() {
        return new DefaultTableModel(new Object[]{"RDV", "Patient", "Médecin", "Début", "Fin", "Motif", "Statut"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void refresh() {
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            long doctorId = principal.role() == RoleType.MEDECIN
                    ? principal.id()
                    : Long.parseLong(doctorField.getText().trim());
            fill(agendaModel, controller.entries(date.atStartOfDay(), date.plusDays(1).atStartOfDay(), doctorId, null));
            fill(queueModel, controller.queueEntries(date.atStartOfDay(), date.plusDays(1).atStartOfDay(), doctorId));
        } catch (DateTimeParseException ex) {
            Alert.error(this, "La date doit respecter le format AAAA-MM-JJ.");
        } catch (NumberFormatException ex) {
            Alert.error(this, "Saisissez un identifiant de médecin valide.");
        } catch (RuntimeException ex) {
            Alert.error(this, ex.getMessage() == null ? "Impossible de charger l'agenda." : ex.getMessage());
        }
    }

    private void fill(DefaultTableModel model, java.util.List<AgendaEntryDto> appointments) {
        model.setRowCount(0);
        for (AgendaEntryDto appointment : appointments) {
            model.addRow(new Object[]{
                    appointment.id(), appointment.patientPrenom()+" "+appointment.patientNom(),
                    appointment.medecinPrenom()+" "+appointment.medecinNom(),
                    appointment.debut(), appointment.fin(), appointment.motif(), appointment.statut()
            });
        }
    }
}
