package com.clinic.ui.panels;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Appointment;
import com.clinic.model.Bill;
import com.clinic.model.Patient;
import com.clinic.model.VisitHistoryRecord;
import com.clinic.model.enums.UserRole;
import com.clinic.patterns.CsvReportExportStrategy;
import com.clinic.patterns.ReportExportStrategy;
import com.clinic.service.ReportService.DoctorPerformanceRow;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Clinical, Operational, and Revenue Analytics Tabbed Reports Panel (FR27-FR30).
 * Uses ReportService SQL queries and CsvReportExportStrategy.
 */
public class ReportsPanel extends JPanel {
    private final ServiceContainer services;
    private final UserRole currentRole;
    private final ReportExportStrategy exportStrategy = new CsvReportExportStrategy();

    private JTextField startDateField;
    private JTextField endDateField;
    private JTabbedPane tabbedPane;

    private EntityTableModelAdapter<Appointment> appointmentModel;
    private EntityTableModelAdapter<DoctorPerformanceRow> doctorModel;
    private EntityTableModelAdapter<VisitHistoryRecord> patientHistoryModel;
    private EntityTableModelAdapter<Bill> revenueModel;
    private JLabel revenueSummaryLabel;
    private JComboBox<Patient> patientSelector;

    public ReportsPanel(ServiceContainer services, UserRole currentRole) {
        this.services = services;
        this.currentRole = currentRole != null ? currentRole : UserRole.ADMINISTRATOR;

        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        runReports();
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Clinical Analytics & Executive Reporting", IconFactory.getReportsIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        String subtitle = currentRole == UserRole.RECEPTIONIST
                ? "Inspect appointment summaries, patient visit-history logs, and billing revenue tables"
                : "Inspect appointment statistics, doctor productivity, patient visits, and revenue tables";
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel filterBar = UIStyle.createCard();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));

        JLabel startLbl = new JLabel("Start Date:");
        startLbl.setFont(UIStyle.FONT_BOLD);
        startDateField = UIStyle.createStyledTextField(10);
        startDateField.setText(LocalDate.now().minusDays(7).toString());

        JLabel endLbl = new JLabel("End Date:");
        endLbl.setFont(UIStyle.FONT_BOLD);
        endDateField = UIStyle.createStyledTextField(10);
        endDateField.setText(LocalDate.now().toString());

        ModernButton runBtn = new ModernButton("Refresh Reports");
        runBtn.addActionListener(e -> runReports());

        ModernButton todayBtn = ModernButton.secondary("Today");
        todayBtn.addActionListener(e -> {
            startDateField.setText(LocalDate.now().toString());
            endDateField.setText(LocalDate.now().toString());
            runReports();
        });

        ModernButton weekBtn = ModernButton.secondary("Last 7 Days");
        weekBtn.addActionListener(e -> {
            startDateField.setText(LocalDate.now().minusDays(7).toString());
            endDateField.setText(LocalDate.now().toString());
            runReports();
        });

        ModernButton exportBtn = ModernButton.secondary("Export CSV");
        exportBtn.addActionListener(e -> exportActiveTab());

        filterBar.add(startLbl);
        filterBar.add(startDateField);
        filterBar.add(endLbl);
        filterBar.add(endDateField);
        filterBar.add(runBtn);
        filterBar.add(todayBtn);
        filterBar.add(weekBtn);
        filterBar.add(exportBtn);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(filterBar, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UIStyle.FONT_BOLD);

        tabbedPane.addTab("Appointment Reports", createAppointmentReportTab());
        if (currentRole == UserRole.ADMINISTRATOR) {
            tabbedPane.addTab("Doctor Performance", createDoctorReportTab());
        }
        tabbedPane.addTab("Patient Visit History", createPatientHistoryTab());
        tabbedPane.addTab("Revenue & Billing", createRevenueReportTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createAppointmentReportTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        String[] cols = {"Appt ID", "Date", "Slot", "Patient", "Doctor", "Department", "Status", "Notes"};
        appointmentModel = new EntityTableModelAdapter<>(cols, a -> new Object[]{
                a.apptId(), a.appointmentDate().toString(), a.timeSlot(), a.patientName(),
                a.doctorName(), a.department(), a.status().name(), a.notes()
        });
        JTable table = new JTable(appointmentModel);
        UIStyle.styleTable(table);
        UIStyle.applyStatusBadge(table, 6);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createDoctorReportTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        String[] cols = {"Doctor ID", "Clinician", "Department", "Total Bookings", "Completed", "Cancelled / No-Show"};
        doctorModel = new EntityTableModelAdapter<>(cols, r -> new Object[]{
                r.doctorId(), r.doctorName(), r.department(), r.totalBookings(), r.completed(), r.noShowOrCancelled()
        });
        JTable table = new JTable(doctorModel);
        UIStyle.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createPatientHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        JLabel lbl = new JLabel("Select Patient:");
        lbl.setFont(UIStyle.FONT_BOLD);
        patientSelector = new JComboBox<>(services.patientService().getAllPatients().toArray(new Patient[0]));
        patientSelector.setFont(UIStyle.FONT_REGULAR);
        patientSelector.setBackground(Color.WHITE);
        patientSelector.addActionListener(e -> loadSelectedPatientHistory());
        top.add(lbl);
        top.add(patientSelector);
        panel.add(top, BorderLayout.NORTH);

        String[] cols = {"Visit Date", "Clinician", "Department", "Symptoms", "Diagnosis", "Prescription Summary"};
        patientHistoryModel = new EntityTableModelAdapter<>(cols, r -> new Object[]{
                r.dateTime(), r.doctorName(), r.department(), r.symptoms(), r.diagnosis(), r.rxSummary()
        });
        JTable table = new JTable(patientHistoryModel);
        UIStyle.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createRevenueReportTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        revenueSummaryLabel = new JLabel("Collected Revenue: Rs. 0.00");
        revenueSummaryLabel.setFont(UIStyle.FONT_HEADER);
        revenueSummaryLabel.setForeground(ThemeColors.SUCCESS);
        panel.add(revenueSummaryLabel, BorderLayout.NORTH);

        String[] cols = {"Bill ID", "Date", "Patient", "Clinician", "Doctor Fee", "Clinic Charge", "Total", "Status", "Method"};
        revenueModel = new EntityTableModelAdapter<>(cols, b -> new Object[]{
                b.billId(), b.createdAt().toLocalDate().toString(), b.patientName(), b.doctorName(),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.0f", b.doctorFee()),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.0f", b.clinicCharge()),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", b.totalAmount()),
                b.status().name(),
                b.paymentMethod() != null ? b.paymentMethod().getDisplayName() : "-"
        });
        JTable table = new JTable(revenueModel);
        UIStyle.styleTable(table);
        UIStyle.applyStatusBadge(table, 7);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    public void runReports() {
        try {
            LocalDate start = LocalDate.parse(startDateField.getText().trim());
            LocalDate end = LocalDate.parse(endDateField.getText().trim());

            appointmentModel.setRows(services.reportService().getAppointmentReport(start, end));
            if (doctorModel != null) {
                doctorModel.setRows(services.reportService().getDoctorPerformanceReport(start, end));
            }
            loadSelectedPatientHistory();

            List<Bill> bills = services.reportService().getRevenueReport(start, end);
            revenueModel.setRows(bills);
            double collected = services.reportService().computeCollectedRevenue(bills);
            revenueSummaryLabel.setText("Collected Revenue (" + start + " to " + end + "): " + UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", collected));
        } catch (DateTimeParseException ex) {
            ToastNotification.showWarning(this, "Invalid Date", "Please enter dates in YYYY-MM-DD format.");
        }
    }

    private void loadSelectedPatientHistory() {
        if (patientSelector == null || patientHistoryModel == null) return;
        Patient p = (Patient) patientSelector.getSelectedItem();
        if (p != null) {
            patientHistoryModel.setRows(services.reportService().getPatientHistoryReport(p.id()));
        }
    }

    private void exportActiveTab() {
        String tabTitle = tabbedPane.getTitleAt(tabbedPane.getSelectedIndex());
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(tabTitle.toLowerCase().replace(" ", "_") + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        EntityTableModelAdapter<?> activeModel = switch (tabTitle) {
            case "Appointment Reports" -> appointmentModel;
            case "Doctor Performance" -> doctorModel;
            case "Patient Visit History" -> patientHistoryModel;
            default -> revenueModel;
        };

        String[] headers = new String[activeModel.getColumnCount()];
        for (int c = 0; c < headers.length; c++) headers[c] = activeModel.getColumnName(c);

        List<String[]> rows = new ArrayList<>();
        for (int r = 0; r < activeModel.getRowCount(); r++) {
            String[] row = new String[headers.length];
            for (int c = 0; c < headers.length; c++) {
                row[c] = String.valueOf(activeModel.getValueAt(r, c));
            }
            rows.add(row);
        }

        try {
            exportStrategy.export(chooser.getSelectedFile(), tabTitle, headers, rows);
            ToastNotification.showSuccess(this, "CSV Exported", "Report saved to " + chooser.getSelectedFile().getName());
        } catch (IOException ex) {
            ToastNotification.showError(this, "Export Failed", ex.getMessage());
        }
    }
}
