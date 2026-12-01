package com.clinic.ui.dialogs;

import com.clinic.di.ServiceContainer;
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
 * Modal Dialog for Registering or Updating Patient Demographics (FR1, FR3, FR5).
 */
public class PatientDialog extends JDialog {
    private final ServiceContainer services;
    private final Patient existingPatient;
    private boolean saved = false;

    private JTextField nameField;
    private JTextField dobField;
    private JComboBox<String> genderCombo;
    private JTextField phoneField;
    private JTextField addressField;
    private JTextField emergencyField;

    public PatientDialog(Window owner, ServiceContainer services, Patient existingPatient) {
        super(owner, existingPatient == null ? "Register New Patient" : "Update Patient Demographics", ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.existingPatient = existingPatient;

        setSize(470, 440);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(existingPatient == null ? "New Patient Intake Form" : "Edit Patient (" + existingPatient.id() + ")");
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(6, 2, 10, 12));

        nameField = UIStyle.createStyledTextField(18);
        dobField = UIStyle.createStyledTextField(18);
        dobField.setText("1995-01-01");
        genderCombo = new JComboBox<>(new String[]{"Female", "Male", "Other"});
        genderCombo.setFont(UIStyle.FONT_REGULAR);
        genderCombo.setBackground(Color.WHITE);
        phoneField = UIStyle.createStyledTextField(18);
        addressField = UIStyle.createStyledTextField(18);
        emergencyField = UIStyle.createStyledTextField(18);

        if (existingPatient != null) {
            nameField.setText(existingPatient.name());
            dobField.setText(existingPatient.dob().toString());
            genderCombo.setSelectedItem(existingPatient.gender());
            phoneField.setText(existingPatient.phone());
            addressField.setText(existingPatient.address());
            emergencyField.setText(existingPatient.emergencyContact());
        }

        addRow(form, "Full Name *:", nameField);
        addRow(form, "Date of Birth (YYYY-MM-DD) *:", dobField);
        addRow(form, "Gender *:", genderCombo);
        addRow(form, "Phone (e.g., 0300-1234567) *:", phoneField);
        addRow(form, "Residential Address *:", addressField);
        addRow(form, "Emergency Contact:", emergencyField);

        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);

        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        ModernButton saveBtn = new ModernButton(existingPatient == null ? "Register Patient" : "Save Changes");
        saveBtn.addActionListener(e -> handleSave());

        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addRow(JPanel panel, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BOLD);
        lbl.setForeground(ThemeColors.TEXT_PRIMARY);
        panel.add(lbl);
        panel.add(field);
    }

    private void handleSave() {
        try {
            LocalDate dob = LocalDate.parse(dobField.getText().trim());
            if (existingPatient == null) {
                services.patientService().registerPatient(
                        nameField.getText(),
                        dob,
                        (String) genderCombo.getSelectedItem(),
                        phoneField.getText(),
                        addressField.getText(),
                        emergencyField.getText()
                );
            } else {
                services.patientService().updatePatient(
                        existingPatient.id(),
                        nameField.getText(),
                        dob,
                        (String) genderCombo.getSelectedItem(),
                        phoneField.getText(),
                        addressField.getText(),
                        emergencyField.getText()
                );
            }
            saved = true;
            dispose();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid Date of Birth format. Use YYYY-MM-DD.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
