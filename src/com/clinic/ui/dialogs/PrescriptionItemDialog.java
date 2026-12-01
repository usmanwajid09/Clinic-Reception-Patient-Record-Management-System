package com.clinic.ui.dialogs;

import com.clinic.model.PrescriptionItem;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modal Dialog for Adding Medicine Name, Dosage, Frequency, Duration & Instructions (FR21).
 */
public class PrescriptionItemDialog extends JDialog {
    private PrescriptionItem createdItem;

    private JTextField medicineField;
    private JTextField dosageField;
    private JComboBox<String> frequencyCombo;
    private JTextField durationField;
    private JTextField instructionsField;

    public PrescriptionItemDialog(Window owner) {
        super(owner, "Add Medication to Prescription", ModalityType.APPLICATION_MODAL);
        setSize(440, 360);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Electronic Prescription Item");
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(5, 2, 10, 10));

        medicineField = UIStyle.createStyledTextField(16);
        dosageField = UIStyle.createStyledTextField(16);
        dosageField.setText("500mg");
        frequencyCombo = new JComboBox<>(new String[]{
                "1-0-1 (Twice Daily)", "1-1-1 (Three Times Daily)", "1-0-0 (Morning)", "0-0-1 (Night)", "SOS (As Needed)"
        });
        frequencyCombo.setFont(UIStyle.FONT_REGULAR);
        frequencyCombo.setBackground(Color.WHITE);
        durationField = UIStyle.createStyledTextField(16);
        durationField.setText("5 Days");
        instructionsField = UIStyle.createStyledTextField(16);
        instructionsField.setText("After meals");

        addRow(form, "Medicine Name *:", medicineField);
        addRow(form, "Dosage *:", dosageField);
        addRow(form, "Frequency *:", frequencyCombo);
        addRow(form, "Duration *:", durationField);
        addRow(form, "Instructions:", instructionsField);

        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton addBtn = new ModernButton("Add Medicine");
        addBtn.addActionListener(e -> handleAdd());
        btnRow.add(cancelBtn);
        btnRow.add(addBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addRow(JPanel p, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BOLD);
        p.add(lbl);
        p.add(field);
    }

    private void handleAdd() {
        String med = medicineField.getText().trim();
        String dose = dosageField.getText().trim();
        String dur = durationField.getText().trim();
        if (med.isBlank() || dose.isBlank() || dur.isBlank()) {
            JOptionPane.showMessageDialog(this, "Medicine name, dosage, and duration are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        createdItem = new PrescriptionItem(med, dose, (String) frequencyCombo.getSelectedItem(), dur, instructionsField.getText().trim());
        dispose();
    }

    public PrescriptionItem getCreatedItem() {
        return createdItem;
    }
}
