package com.clinic.ui.dialogs;

import com.clinic.config.AppConfig;
import com.clinic.di.ServiceContainer;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modal Dialog for Registering a New Clinician & Associating Department (FR6, FR7).
 */
public class DoctorDialog extends JDialog {
    private final ServiceContainer services;
    private boolean saved = false;

    private JTextField nameField;
    private JComboBox<String> departmentCombo;
    private JTextField specializationField;
    private JTextField qualificationField;
    private JTextField feeField;

    public DoctorDialog(Window owner, ServiceContainer services) {
        super(owner, "Register New Doctor", ModalityType.APPLICATION_MODAL);
        this.services = services;
        setSize(460, 410);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Onboard New Clinician");
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(5, 2, 10, 12));

        nameField = UIStyle.createStyledTextField(18);
        departmentCombo = new JComboBox<>(AppConfig.DEPARTMENTS.toArray(new String[0]));
        departmentCombo.setFont(UIStyle.FONT_REGULAR);
        departmentCombo.setBackground(Color.WHITE);
        specializationField = UIStyle.createStyledTextField(18);
        qualificationField = UIStyle.createStyledTextField(18);
        feeField = UIStyle.createStyledTextField(18);
        feeField.setText("2000");

        addRow(form, "Doctor Full Name *:", nameField);
        addRow(form, "Department *:", departmentCombo);
        addRow(form, "Specialization *:", specializationField);
        addRow(form, "Qualifications *:", qualificationField);
        addRow(form, "Consultation Fee (Rs.) *:", feeField);

        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);

        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        ModernButton saveBtn = new ModernButton("Save Clinician");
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
            double fee = Double.parseDouble(feeField.getText().trim());
            services.doctorService().registerDoctor(
                    nameField.getText(),
                    (String) departmentCombo.getSelectedItem(),
                    specializationField.getText(),
                    qualificationField.getText(),
                    fee
            );
            saved = true;
            dispose();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Consultation fee must be a valid number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
