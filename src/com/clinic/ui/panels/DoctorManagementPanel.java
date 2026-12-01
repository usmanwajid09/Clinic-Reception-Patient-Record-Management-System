package com.clinic.ui.panels;

import com.clinic.config.AppConfig;
import com.clinic.di.ServiceContainer;
import com.clinic.model.Doctor;
import com.clinic.model.enums.UserRole;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.dialogs.DoctorAvailabilityDialog;
import com.clinic.ui.dialogs.DoctorDialog;
import com.clinic.ui.dialogs.DoctorScheduleDialog;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Clinician Directory, Schedule Configuration, and Duty Availability Panel (FR6-FR10).
 */
public class DoctorManagementPanel extends JPanel {
    private final ServiceContainer services;
    private final UserRole currentRole;

    private JTable doctorTable;
    private EntityTableModelAdapter<Doctor> tableModel;
    private JComboBox<String> departmentFilter;
    private JComboBox<String> specializationFilter;

    private ModernButton registerBtn;
    private ModernButton scheduleBtn;
    private ModernButton availBtn;

    public DoctorManagementPanel(ServiceContainer services, UserRole currentRole) {
        this.services = services;
        this.currentRole = currentRole != null ? currentRole : UserRole.ADMINISTRATOR;

        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        applyRoleVisibility();
        loadDoctors();

        services.eventBus().subscribe(topic -> {
            if (ClinicEventBus.TOPIC_DOCTORS.equals(topic)) {
                SwingUtilities.invokeLater(this::loadDoctors);
            }
        });
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Clinician Directory & Schedule Operations", IconFactory.getDoctorsIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Browse specialists by department, toggle duty status, and configure clinician timetables");
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel toolbar = new JPanel(new BorderLayout(16, 0));
        toolbar.setOpaque(false);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBox.setOpaque(false);

        JLabel deptLabel = new JLabel("Department:");
        deptLabel.setFont(UIStyle.FONT_BOLD);
        departmentFilter = new JComboBox<>();
        departmentFilter.setFont(UIStyle.FONT_REGULAR);
        departmentFilter.setBackground(Color.WHITE);
        departmentFilter.addItem("All Departments");
        for (String d : AppConfig.DEPARTMENTS) {
            departmentFilter.addItem(d);
        }
        departmentFilter.addActionListener(e -> filterDoctors());

        JLabel specLabel = new JLabel("Specialization:");
        specLabel.setFont(UIStyle.FONT_BOLD);
        specializationFilter = new JComboBox<>();
        specializationFilter.setFont(UIStyle.FONT_REGULAR);
        specializationFilter.setBackground(Color.WHITE);
        populateSpecFilter();
        specializationFilter.addActionListener(e -> filterDoctors());

        filterBox.add(deptLabel);
        filterBox.add(departmentFilter);
        filterBox.add(specLabel);
        filterBox.add(specializationFilter);

        JPanel btnBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBox.setOpaque(false);

        registerBtn = new ModernButton("+ Register Doctor");
        registerBtn.addActionListener(e -> {
            DoctorDialog dialog = new DoctorDialog(SwingUtilities.getWindowAncestor(this), services);
            dialog.setVisible(true);
            if (dialog.isSaved()) {
                populateSpecFilter();
                loadDoctors();
                ToastNotification.showSuccess(this, "Doctor Registered", "New clinician saved to SQLite database.");
            }
        });

        scheduleBtn = ModernButton.secondary("Configure Schedule");
        scheduleBtn.addActionListener(e -> handleScheduleConfig());

        availBtn = ModernButton.secondary("Toggle Availability");
        availBtn.addActionListener(e -> handleAvailabilityToggle());

        btnBox.add(availBtn);
        btnBox.add(scheduleBtn);
        btnBox.add(registerBtn);

        toolbar.add(filterBox, BorderLayout.WEST);
        toolbar.add(btnBox, BorderLayout.EAST);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(toolbar, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = {"Doctor ID", "Doctor Name", "Department", "Specialization", "Qualifications", "Consultation Fee", "Working Days", "Today's Status"};
        tableModel = new EntityTableModelAdapter<>(columns, d -> new Object[]{
                d.id(),
                d.name(),
                d.department(),
                d.specialization(),
                d.qualification(),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.0f", d.fee()),
                d.workingDaysSummary(),
                d.availabilityStatus().name()
        });

        doctorTable = new JTable(tableModel);
        UIStyle.styleTable(doctorTable);
        UIStyle.applyStatusBadge(doctorTable, 7);

        JScrollPane scrollPane = new JScrollPane(doctorTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void populateSpecFilter() {
        if (specializationFilter == null) return;
        String current = (String) specializationFilter.getSelectedItem();
        specializationFilter.removeAllItems();
        specializationFilter.addItem("All Specializations");
        services.doctorService().getAllDoctors().stream()
                .map(Doctor::specialization)
                .distinct()
                .sorted()
                .forEach(specializationFilter::addItem);
        if (current != null) specializationFilter.setSelectedItem(current);
    }

    private void applyRoleVisibility() {
        boolean isAdmin = currentRole == UserRole.ADMINISTRATOR;
        registerBtn.setVisible(isAdmin);
        scheduleBtn.setVisible(isAdmin);
        availBtn.setVisible(isAdmin || currentRole == UserRole.RECEPTIONIST);
    }

    public void loadDoctors() {
        filterDoctors();
    }

    private void filterDoctors() {
        String dept = (String) departmentFilter.getSelectedItem();
        String spec = (String) specializationFilter.getSelectedItem();
        tableModel.setRows(services.doctorService().filterDoctors(dept, spec));
    }

    private Doctor getSelectedDoctor() {
        int row = doctorTable.getSelectedRow();
        if (row < 0) {
            ToastNotification.showWarning(this, "Selection Required", "Please select a doctor from the directory first.");
            return null;
        }
        return tableModel.getRowAt(row);
    }

    private void handleScheduleConfig() {
        Doctor doc = getSelectedDoctor();
        if (doc == null) return;
        DoctorScheduleDialog dialog = new DoctorScheduleDialog(SwingUtilities.getWindowAncestor(this), services, doc);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadDoctors();
            ToastNotification.showSuccess(this, "Schedule Saved", "Working days and slots updated for " + doc.name());
        }
    }

    private void handleAvailabilityToggle() {
        Doctor doc = getSelectedDoctor();
        if (doc == null) return;
        DoctorAvailabilityDialog dialog = new DoctorAvailabilityDialog(SwingUtilities.getWindowAncestor(this), services, doc);
        dialog.setVisible(true);
        if (dialog.isUpdated()) {
            loadDoctors();
            ToastNotification.showSuccess(this, "Availability Updated", doc.name() + " duty status saved.");
        }
    }
}
