package com.clinic.ui.panels;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.model.User;
import com.clinic.model.enums.AppointmentStatus;
import com.clinic.model.enums.UserRole;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.components.StatCard;
import com.clinic.ui.dialogs.BookAppointmentDialog;
import com.clinic.ui.dialogs.RescheduleAppointmentDialog;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Appointment Scheduling, Token Display, and Queue Management Panel (FR11-FR16).
 */
public class AppointmentManagementPanel extends JPanel {
    private final ServiceContainer services;
    private final User currentUser;

    private JTable appointmentTable;
    private EntityTableModelAdapter<Appointment> tableModel;
    private JComboBox<String> doctorFilter;
    private JComboBox<String> statusFilter;
    private JTextField dateFilterField;

    private StatCard totalScheduledCard;
    private StatCard totalCompletedCard;
    private StatCard totalNoShowCard;

    private ModernButton bookBtn;
    private ModernButton rescheduleBtn;
    private ModernButton cancelBtn;
    private ModernButton noShowBtn;

    public AppointmentManagementPanel(ServiceContainer services, User currentUser) {
        this.services = services;
        this.currentUser = currentUser;

        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        applyRoleVisibility();
        loadAppointments();

        services.eventBus().subscribe(topic -> {
            if (ClinicEventBus.TOPIC_APPOINTMENTS.equals(topic) || ClinicEventBus.TOPIC_DOCTORS.equals(topic)) {
                SwingUtilities.invokeLater(this::loadAppointments);
            }
        });
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 14));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Appointment Scheduling & Queue Management", IconFactory.getAppointmentsIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Manage daily appointment tokens, slot bookings, rescheduling, and status queues");
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 14, 0));
        statsPanel.setOpaque(false);

        totalScheduledCard = new StatCard("Active Scheduled", "0", "Awaiting consultation", ThemeColors.INFO);
        totalCompletedCard = new StatCard("Consultations Completed", "0", "Seen by clinician", ThemeColors.SUCCESS);
        totalNoShowCard = new StatCard("No-Show / Cancelled", "0", "Unfulfilled visits", ThemeColors.WARNING);

        statsPanel.add(totalScheduledCard);
        statsPanel.add(totalCompletedCard);
        statsPanel.add(totalNoShowCard);

        JPanel toolbar = new JPanel(new BorderLayout(16, 0));
        toolbar.setOpaque(false);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBox.setOpaque(false);

        JLabel docLabel = new JLabel("Doctor:");
        docLabel.setFont(UIStyle.FONT_BOLD);
        doctorFilter = new JComboBox<>();
        doctorFilter.setFont(UIStyle.FONT_REGULAR);
        doctorFilter.setBackground(Color.WHITE);
        doctorFilter.addItem("All Doctors");
        for (Doctor d : services.doctorService().getAllDoctors()) {
            doctorFilter.addItem(d.name() + " (" + d.id() + ")");
        }
        doctorFilter.addActionListener(e -> filterAppointments());

        JLabel statusLabel = new JLabel("Status:");
        statusLabel.setFont(UIStyle.FONT_BOLD);
        statusFilter = new JComboBox<>(new String[]{"All Statuses", "SCHEDULED", "COMPLETED", "CANCELLED", "NO_SHOW"});
        statusFilter.setFont(UIStyle.FONT_REGULAR);
        statusFilter.setBackground(Color.WHITE);
        statusFilter.addActionListener(e -> filterAppointments());

        JLabel dateLabel = new JLabel("Date:");
        dateLabel.setFont(UIStyle.FONT_BOLD);
        dateFilterField = UIStyle.createStyledTextField(10);
        dateFilterField.setText(LocalDate.now().toString());

        ModernButton applyDateBtn = ModernButton.secondary("Filter Date");
        applyDateBtn.addActionListener(e -> filterAppointments());

        ModernButton clearDateBtn = ModernButton.secondary("Show All");
        clearDateBtn.addActionListener(e -> {
            dateFilterField.setText("");
            filterAppointments();
        });

        filterBox.add(docLabel);
        filterBox.add(doctorFilter);
        filterBox.add(statusLabel);
        filterBox.add(statusFilter);
        filterBox.add(dateLabel);
        filterBox.add(dateFilterField);
        filterBox.add(applyDateBtn);
        filterBox.add(clearDateBtn);

        JPanel btnBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnBox.setOpaque(false);

        noShowBtn = ModernButton.secondary("Mark No-Show");
        noShowBtn.addActionListener(e -> updateSelectedStatus(AppointmentStatus.NO_SHOW));

        rescheduleBtn = ModernButton.secondary("Reschedule");
        rescheduleBtn.addActionListener(e -> handleReschedule());

        cancelBtn = ModernButton.danger("Cancel");
        cancelBtn.addActionListener(e -> updateSelectedStatus(AppointmentStatus.CANCELLED));

        bookBtn = new ModernButton("+ Book Appointment");
        bookBtn.addActionListener(e -> {
            BookAppointmentDialog dialog = new BookAppointmentDialog(SwingUtilities.getWindowAncestor(this), services);
            dialog.setVisible(true);
            if (dialog.isBooked()) {
                loadAppointments();
                ToastNotification.showSuccess(this, "Appointment Booked", "New appointment persisted to SQLite database.");
            }
        });

        btnBox.add(noShowBtn);
        btnBox.add(rescheduleBtn);
        btnBox.add(cancelBtn);
        btnBox.add(bookBtn);

        toolbar.add(filterBox, BorderLayout.WEST);
        toolbar.add(btnBox, BorderLayout.EAST);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(statsPanel, BorderLayout.CENTER);
        topPanel.add(toolbar, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        String[] cols = {"Token #", "Appt ID", "Date", "Time Slot", "Patient", "Doctor", "Department", "Status", "Notes"};
        tableModel = new EntityTableModelAdapter<>(cols, a -> new Object[]{
                String.format("#%02d", a.tokenNumber()),
                a.apptId(),
                a.appointmentDate().toString(),
                a.timeSlot(),
                a.patientName() + " (" + a.patientId() + ")",
                a.doctorName(),
                a.department(),
                a.status().name(),
                a.notes()
        });

        appointmentTable = new JTable(tableModel);
        UIStyle.styleTable(appointmentTable);
        UIStyle.applyStatusBadge(appointmentTable, 7);

        JScrollPane scrollPane = new JScrollPane(appointmentTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void applyRoleVisibility() {
        boolean isDoctor = currentUser != null && currentUser.role() == UserRole.DOCTOR;
        bookBtn.setVisible(!isDoctor);
        rescheduleBtn.setVisible(!isDoctor);
        cancelBtn.setVisible(!isDoctor);
        noShowBtn.setVisible(!isDoctor);
        if (isDoctor && currentUser.linkedDoctorId() != null) {
            for (int i = 0; i < doctorFilter.getItemCount(); i++) {
                if (doctorFilter.getItemAt(i).contains(currentUser.linkedDoctorId())) {
                    doctorFilter.setSelectedIndex(i);
                    doctorFilter.setEnabled(false);
                    break;
                }
            }
        }
    }

    public void loadAppointments() {
        filterAppointments();
    }

    private void filterAppointments() {
        String selectedDoc = (String) doctorFilter.getSelectedItem();
        String selectedStatus = (String) statusFilter.getSelectedItem();
        String dateText = dateFilterField.getText().trim();

        List<Appointment> filtered = services.appointmentService().getAllAppointments().stream()
                .filter(a -> selectedDoc == null || "All Doctors".equals(selectedDoc) || selectedDoc.contains(a.doctorId()))
                .filter(a -> selectedStatus == null || "All Statuses".equals(selectedStatus) || a.status().name().equals(selectedStatus))
                .filter(a -> dateText.isEmpty() || a.appointmentDate().toString().equals(dateText))
                .toList();

        tableModel.setRows(filtered);

        long scheduled = filtered.stream().filter(a -> a.status() == AppointmentStatus.SCHEDULED).count();
        long completed = filtered.stream().filter(a -> a.status() == AppointmentStatus.COMPLETED).count();
        long missed = filtered.stream().filter(a -> a.status() == AppointmentStatus.CANCELLED || a.status() == AppointmentStatus.NO_SHOW).count();

        totalScheduledCard.setValue(String.valueOf(scheduled));
        totalCompletedCard.setValue(String.valueOf(completed));
        totalNoShowCard.setValue(String.valueOf(missed));
    }

    private Appointment getSelectedAppointment() {
        int row = appointmentTable.getSelectedRow();
        if (row < 0) {
            ToastNotification.showWarning(this, "Selection Required", "Please select an appointment row first.");
            return null;
        }
        return tableModel.getRowAt(row);
    }

    private void handleReschedule() {
        Appointment appt = getSelectedAppointment();
        if (appt == null) return;
        RescheduleAppointmentDialog dialog = new RescheduleAppointmentDialog(SwingUtilities.getWindowAncestor(this), services, appt);
        dialog.setVisible(true);
        if (dialog.isRescheduled()) {
            loadAppointments();
            ToastNotification.showSuccess(this, "Rescheduled", "Appointment slot updated in database.");
        }
    }

    private void updateSelectedStatus(AppointmentStatus newStatus) {
        Appointment appt = getSelectedAppointment();
        if (appt == null) return;
        try {
            services.appointmentService().updateStatus(appt.apptId(), newStatus);
            loadAppointments();
            ToastNotification.showInfo(this, "Status Updated", appt.apptId() + " marked " + newStatus.name());
        } catch (ValidationException ex) {
            ToastNotification.showWarning(this, "Action Blocked", ex.getMessage());
        }
    }
}
