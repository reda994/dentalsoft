package ma.dentalsoft.ui.modules.indicateurs.view;

import ma.dentalsoft.domain.indicateurs.IndicateursDashboardDTO;
import ma.dentalsoft.ui.modules.indicateurs.controller.api.IndicateursController;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class IndicateursDashboardView extends JPanel {
    private final IndicateursController controller;
    private final JTextField dateDebutField = new JTextField(10);
    private final JTextField dateFinField = new JTextField(10);
    private final JLabel rdvValue = metricValue();
    private final JLabel queueValue = metricValue();
    private final JLabel patientsValue = metricValue();
    private final JLabel consultationsValue = metricValue();
    private final JLabel periodLabel = new JLabel("Période : —");
    private final JButton refreshButton = Theme.primaryButton("Actualiser");
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    public IndicateursDashboardView(IndicateursController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        setBackground(Theme.BACKGROUND);
        add(buildPeriodPanel(), BorderLayout.NORTH);
        add(buildMetricsPanel(), BorderLayout.CENTER);
        refreshButton.addActionListener(event -> refresh());
        LocalDate today = LocalDate.now();
        dateDebutField.setText(formatter.format(today));
        dateFinField.setText(formatter.format(today));
        refresh();
    }

    private JPanel buildPeriodPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        panel.add(new JLabel("Du (jj/MM/aaaa) :"));
        panel.add(dateDebutField);
        panel.add(new JLabel("Au (jj/MM/aaaa) :"));
        panel.add(dateFinField);
        panel.add(refreshButton);
        panel.add(periodLabel);
        return panel;
    }

    private JPanel buildMetricsPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 14, 14));
        panel.setOpaque(false);
        panel.add(metricCard("RDV aujourd'hui", rdvValue));
        panel.add(metricCard("File d'attente aujourd'hui", queueValue));
        panel.add(metricCard("Patients reçus sur la période", patientsValue));
        panel.add(metricCard("Consultations validées sur la période", consultationsValue));
        return panel;
    }

    private JPanel metricCard(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.subtitleFont());
        titleLabel.setForeground(Theme.TEXT_MUTED);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JLabel metricValue() {
        JLabel label = new JLabel("—", SwingConstants.CENTER);
        label.setFont(Theme.font(Font.BOLD, 32));
        label.setForeground(Theme.PRIMARY);
        return label;
    }

    private void refresh() {
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(dateDebutField.getText().trim(), formatter);
            end = LocalDate.parse(dateFinField.getText().trim(), formatter);
        } catch (DateTimeParseException e) {
            showError("Saisissez les dates au format jj/MM/aaaa");
            return;
        }
        if (end.isBefore(start)) {
            showError("La date de fin doit être égale ou postérieure au début");
            return;
        }
        refreshButton.setEnabled(false);
        new SwingWorker<IndicateursDashboardDTO, Void>() {
            @Override protected IndicateursDashboardDTO doInBackground() {
                return controller.getDashboard(start, end);
            }

            @Override protected void done() {
                refreshButton.setEnabled(true);
                try { display(get()); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void display(IndicateursDashboardDTO indicators) {
        rdvValue.setText(String.valueOf(indicators.rdvDuJour()));
        queueValue.setText(String.valueOf(indicators.fileAttente()));
        patientsValue.setText(String.valueOf(indicators.patientsRecus()));
        consultationsValue.setText(String.valueOf(indicators.consultations()));
        String period = formatter.format(indicators.dateDebut()) + " – " + formatter.format(indicators.dateFin());
        periodLabel.setText("Période : " + period);
    }

    private void showError(Exception exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        showError(cause.getMessage() == null ? "Une erreur est survenue" : cause.getMessage());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
