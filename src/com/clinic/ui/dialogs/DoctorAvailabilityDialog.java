package com.clinic.ui.dialogs;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Doctor;
import com.clinic.model.enums.DoctorAvailability;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modal Dialog for Updating Clinician Daily Duty Availability (FR9).
 */
public class DoctorAvailabilityDialog extends JDialog {
    private final ServiceContainer services;
    private final Doctor doctor;
    private boolean updated = false;
    private JComboBox<DoctorAvailability> statusCombo;

    public DoctorAvailabilityDialog(Window owner, ServiceContainer services, Doctor doctor) {
        super(owner, "Duty Availability - " + doctor.name(), ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.doctor = doctor;

        setSize(410, 240);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(doctor.name() + " (" + doctor.department() + ")");
        title.setFont(UIStyle.FONT_HEADER);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel card = UIStyle.createCard();
        card.setLayout(new GridLayout(2, 1, 0, 8));
        JLabel lbl = new JLabel("Select Current Duty Availability Status:");
        lbl.setFont(UIStyle.FONT_BOLD);
        statusCombo = new JComboBox<>(DoctorAvailability.values());
        statusCombo.setSelectedItem(doctor.availabilityStatus());
        statusCombo.setFont(UIStyle.FONT_REGULAR);
        statusCombo.setBackground(Color.WHITE);
        card.add(lbl);
        card.add(statusCombo);
        root.add(card, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = new ModernButton("Update Status");
        saveBtn.addActionListener(e -> {
            DoctorAvailability chosen = (DoctorAvailability) statusCombo.getSelectedItem();
            services.doctorService().updateAvailability(doctor.id(), chosen);
            updated = true;
            dispose();
        });
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public boolean isUpdated() {
        return updated;
    }
}
