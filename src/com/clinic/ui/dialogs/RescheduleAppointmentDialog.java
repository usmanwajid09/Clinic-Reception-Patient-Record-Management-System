package com.clinic.ui.dialogs;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Modal Dialog for Rescheduling an Appointment with FR13 Conflict Checking (FR14).
 */
public class RescheduleAppointmentDialog extends JDialog {
    private final ServiceContainer services;
    private final Appointment appointment;
    private boolean rescheduled = false;

    private JTextField dateField;
    private JComboBox<String> slotCombo;

    public RescheduleAppointmentDialog(Window owner, ServiceContainer services, Appointment appointment) {
        super(owner, "Reschedule Appointment - " + appointment.apptId(), ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.appointment = appointment;

        setSize(430, 290);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(appointment.patientName() + " with " + appointment.doctorName());
        title.setFont(UIStyle.FONT_HEADER);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(2, 2, 10, 12));

        dateField = UIStyle.createStyledTextField(14);
        dateField.setText(appointment.appointmentDate().toString());

        slotCombo = new JComboBox<>();
        slotCombo.setFont(UIStyle.FONT_REGULAR);
        slotCombo.setBackground(Color.WHITE);
        Doctor doc = services.doctorService().findById(appointment.doctorId()).orElse(null);
        if (doc != null) {
            for (String s : doc.timeSlots()) {
                slotCombo.addItem(s);
            }
        }
        slotCombo.setSelectedItem(appointment.timeSlot());

        JLabel dateLbl = new JLabel("New Date (YYYY-MM-DD):");
        dateLbl.setFont(UIStyle.FONT_BOLD);
        JLabel slotLbl = new JLabel("New Time Slot:");
        slotLbl.setFont(UIStyle.FONT_BOLD);

        form.add(dateLbl);
        form.add(dateField);
        form.add(slotLbl);
        form.add(slotCombo);
        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = new ModernButton("Save New Slot");
        saveBtn.addActionListener(e -> handleSave());
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void handleSave() {
        try {
            LocalDate newDate = LocalDate.parse(dateField.getText().trim());
            String newSlot = (String) slotCombo.getSelectedItem();
            services.appointmentService().rescheduleAppointment(appointment.apptId(), newDate, newSlot);
            rescheduled = true;
            dispose();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Reschedule Conflict", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean isRescheduled() {
        return rescheduled;
    }
}
