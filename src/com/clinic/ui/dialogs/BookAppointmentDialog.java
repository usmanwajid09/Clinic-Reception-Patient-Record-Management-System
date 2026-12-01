package com.clinic.ui.dialogs;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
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
 * Modal Dialog for Booking Appointments with Real-Time FR13 Double-Booking Prevention.
 */
public class BookAppointmentDialog extends JDialog {
    private final ServiceContainer services;
    private boolean booked = false;

    private JComboBox<Patient> patientCombo;
    private JComboBox<Doctor> doctorCombo;
    private JTextField dateField;
    private JComboBox<String> slotCombo;
    private JLabel slotStatusLabel;
    private JTextField notesField;

    public BookAppointmentDialog(Window owner, ServiceContainer services) {
        super(owner, "Book New Appointment", ModalityType.APPLICATION_MODAL);
        this.services = services;
        setSize(500, 440);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Schedule Outpatient Appointment");
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(6, 2, 10, 10));

        patientCombo = new JComboBox<>(services.patientService().getAllPatients().toArray(new Patient[0]));
        patientCombo.setFont(UIStyle.FONT_REGULAR);
        patientCombo.setBackground(Color.WHITE);

        doctorCombo = new JComboBox<>(services.doctorService().getAllDoctors().toArray(new Doctor[0]));
        doctorCombo.setFont(UIStyle.FONT_REGULAR);
        doctorCombo.setBackground(Color.WHITE);

        dateField = UIStyle.createStyledTextField(14);
        dateField.setText(LocalDate.now().toString());

        slotCombo = new JComboBox<>();
        slotCombo.setFont(UIStyle.FONT_REGULAR);
        slotCombo.setBackground(Color.WHITE);

        slotStatusLabel = new JLabel("Select a slot to check availability");
        slotStatusLabel.setFont(UIStyle.FONT_SMALL);

        notesField = UIStyle.createStyledTextField(18);

        doctorCombo.addActionListener(e -> refreshSlots());
        slotCombo.addActionListener(e -> checkSlotConflict());
        dateField.addActionListener(e -> checkSlotConflict());

        addRow(form, "Patient *:", patientCombo);
        addRow(form, "Doctor *:", doctorCombo);
        addRow(form, "Date (YYYY-MM-DD) *:", dateField);
        addRow(form, "Time Slot *:", slotCombo);
        addRow(form, "Slot Availability:", slotStatusLabel);
        addRow(form, "Visit Reason / Notes:", notesField);

        refreshSlots();
        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton bookBtn = new ModernButton("Confirm Booking");
        bookBtn.addActionListener(e -> handleBook());
        btnRow.add(cancelBtn);
        btnRow.add(bookBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addRow(JPanel p, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BOLD);
        p.add(lbl);
        p.add(field);
    }

    private void refreshSlots() {
        slotCombo.removeAllItems();
        Doctor doc = (Doctor) doctorCombo.getSelectedItem();
        if (doc != null) {
            for (String s : doc.timeSlots()) {
                slotCombo.addItem(s);
            }
        }
        checkSlotConflict();
    }

    private void checkSlotConflict() {
        Doctor doc = (Doctor) doctorCombo.getSelectedItem();
        String slot = (String) slotCombo.getSelectedItem();
        if (doc == null || slot == null) return;
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            boolean occupied = services.appointmentService().isSlotOccupied(doc.id(), date, slot, null);
            if (occupied) {
                slotStatusLabel.setText("● OCCUPIED (Double-Booking Blocked)");
                slotStatusLabel.setForeground(ThemeColors.DANGER);
            } else {
                slotStatusLabel.setText("● AVAILABLE");
                slotStatusLabel.setForeground(ThemeColors.SUCCESS);
            }
        } catch (DateTimeParseException ex) {
            slotStatusLabel.setText("Enter valid YYYY-MM-DD date");
            slotStatusLabel.setForeground(ThemeColors.WARNING);
        }
    }

    private void handleBook() {
        Patient patient = (Patient) patientCombo.getSelectedItem();
        Doctor doctor = (Doctor) doctorCombo.getSelectedItem();
        String slot = (String) slotCombo.getSelectedItem();
        if (patient == null || doctor == null || slot == null) {
            JOptionPane.showMessageDialog(this, "Please select patient, doctor, and time slot.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            services.appointmentService().bookAppointment(patient.id(), doctor.id(), date, slot, notesField.getText());
            booked = true;
            dispose();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Booking Conflict / Validation", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean isBooked() {
        return booked;
    }
}
