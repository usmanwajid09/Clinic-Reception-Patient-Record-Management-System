package com.clinic.ui.dialogs;

import com.clinic.config.AppConfig;
import com.clinic.di.ServiceContainer;
import com.clinic.model.Doctor;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal Dialog for Configuring Doctor Working Days and Time Slots (FR8).
 */
public class DoctorScheduleDialog extends JDialog {
    private static final String[] DAYS = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"};
    private final ServiceContainer services;
    private final Doctor doctor;
    private boolean saved = false;

    private final List<JCheckBox> dayBoxes = new ArrayList<>();
    private final List<JCheckBox> slotBoxes = new ArrayList<>();

    public DoctorScheduleDialog(Window owner, ServiceContainer services, Doctor doctor) {
        super(owner, "Configure Schedule - " + doctor.name(), ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.doctor = doctor;

        setSize(520, 440);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Weekly Schedule: " + doctor.name());
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 12));
        center.setOpaque(false);

        JPanel daysCard = UIStyle.createCard();
        daysCard.setLayout(new BorderLayout(0, 8));
        JLabel daysLbl = new JLabel("Working Days:");
        daysLbl.setFont(UIStyle.FONT_BOLD);
        daysCard.add(daysLbl, BorderLayout.NORTH);

        JPanel daysGrid = new JPanel(new GridLayout(2, 3, 8, 6));
        daysGrid.setOpaque(false);
        for (String day : DAYS) {
            JCheckBox cb = new JCheckBox(day, doctor.workingDays().contains(day));
            cb.setOpaque(false);
            cb.setFont(UIStyle.FONT_REGULAR);
            dayBoxes.add(cb);
            daysGrid.add(cb);
        }
        daysCard.add(daysGrid, BorderLayout.CENTER);

        JPanel slotsCard = UIStyle.createCard();
        slotsCard.setLayout(new BorderLayout(0, 8));
        JLabel slotsLbl = new JLabel("Consultation Time Slots:");
        slotsLbl.setFont(UIStyle.FONT_BOLD);
        slotsCard.add(slotsLbl, BorderLayout.NORTH);

        JPanel slotsGrid = new JPanel(new GridLayout(0, 4, 6, 6));
        slotsGrid.setOpaque(false);
        for (String slot : AppConfig.STANDARD_TIME_SLOTS) {
            JCheckBox cb = new JCheckBox(slot, doctor.timeSlots().contains(slot));
            cb.setOpaque(false);
            cb.setFont(UIStyle.FONT_SMALL);
            slotBoxes.add(cb);
            slotsGrid.add(cb);
        }
        slotsCard.add(slotsGrid, BorderLayout.CENTER);

        center.add(daysCard);
        center.add(slotsCard);
        root.add(center, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);

        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = new ModernButton("Save Schedule");
        saveBtn.addActionListener(e -> handleSave());

        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void handleSave() {
        List<String> selectedDays = dayBoxes.stream().filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();
        List<String> selectedSlots = slotBoxes.stream().filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();
        if (selectedDays.isEmpty() || selectedSlots.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select at least one working day and one time slot.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        services.doctorService().updateSchedule(doctor.id(), selectedDays, selectedSlots);
        saved = true;
        dispose();
    }

    public boolean isSaved() {
        return saved;
    }
}
