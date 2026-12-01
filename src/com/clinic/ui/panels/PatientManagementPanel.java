package com.clinic.ui.panels;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Patient;
import com.clinic.model.enums.UserRole;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.dialogs.PatientDialog;
import com.clinic.ui.dialogs.PatientHistoryDialog;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * Patient Registration Desk, Live Directory Search, and Visit History Panel (FR1-FR5).
 */
public class PatientManagementPanel extends JPanel {
    private final ServiceContainer services;
    private final UserRole currentRole;

    private JTable patientTable;
    private EntityTableModelAdapter<Patient> tableModel;
    private JTextField searchField;
    private ModernButton registerBtn;
    private ModernButton updateBtn;

    public PatientManagementPanel(ServiceContainer services, UserRole currentRole) {
        this.services = services;
        this.currentRole = currentRole != null ? currentRole : UserRole.RECEPTIONIST;

        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        applyRoleVisibility();
        loadPatients();

        services.eventBus().subscribe(topic -> {
            if (ClinicEventBus.TOPIC_PATIENTS.equals(topic)) {
                SwingUtilities.invokeLater(this::loadPatients);
            }
        });
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Patient Registration & Medical Records", IconFactory.getPatientsIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Register walk-in patients, search records by ID, name, or phone, and inspect visit logs");
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel actionsBar = new JPanel(new BorderLayout(16, 0));
        actionsBar.setOpaque(false);

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        JLabel searchLabel = new JLabel("Search Directory:");
        searchLabel.setFont(UIStyle.FONT_BOLD);
        searchField = UIStyle.createStyledTextField(22);
        searchField.setToolTipText("Filter table by Patient ID, Name, or Phone");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterPatients(); }
            public void removeUpdate(DocumentEvent e) { filterPatients(); }
            public void changedUpdate(DocumentEvent e) { filterPatients(); }
        });
        searchBox.add(searchLabel);
        searchBox.add(searchField);

        JPanel btnBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBox.setOpaque(false);

        registerBtn = new ModernButton("+ Register New Patient");
        registerBtn.addActionListener(e -> {
            PatientDialog dialog = new PatientDialog(SwingUtilities.getWindowAncestor(this), services, null);
            dialog.setVisible(true);
            if (dialog.isSaved()) {
                loadPatients();
                ToastNotification.showSuccess(this, "Patient Registered", "Patient saved to clinic database.");
            }
        });

        updateBtn = ModernButton.secondary("Update Demographics");
        updateBtn.addActionListener(e -> handleUpdatePatient());

        ModernButton historyBtn = ModernButton.secondary("View Visit History");
        historyBtn.addActionListener(e -> handleViewHistory());

        btnBox.add(historyBtn);
        btnBox.add(updateBtn);
        btnBox.add(registerBtn);

        actionsBar.add(searchBox, BorderLayout.WEST);
        actionsBar.add(btnBox, BorderLayout.EAST);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(actionsBar, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        String[] cols = {"Patient ID", "Full Name", "Date of Birth", "Gender", "Phone", "Address", "Emergency Contact"};
        tableModel = new EntityTableModelAdapter<>(cols, p -> new Object[]{
                p.id(), p.name(), p.dob().toString(), p.gender(), p.phone(), p.address(), p.emergencyContact()
        });

        patientTable = new JTable(tableModel);
        UIStyle.styleTable(patientTable);
        JScrollPane scroll = new JScrollPane(patientTable);
        scroll.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);
    }

    private void applyRoleVisibility() {
        boolean canEdit = currentRole == UserRole.RECEPTIONIST;
        registerBtn.setVisible(canEdit);
        updateBtn.setVisible(canEdit);
    }

    public void loadPatients() {
        filterPatients();
    }

    private void filterPatients() {
        String query = searchField != null ? searchField.getText() : "";
        tableModel.setRows(services.patientService().searchPatients(query));
    }

    private Patient getSelectedPatient() {
        int row = patientTable.getSelectedRow();
        if (row < 0) {
            ToastNotification.showWarning(this, "Selection Required", "Please select a patient from the directory first.");
            return null;
        }
        return tableModel.getRowAt(row);
    }

    private void handleUpdatePatient() {
        Patient selected = getSelectedPatient();
        if (selected == null) return;
        PatientDialog dialog = new PatientDialog(SwingUtilities.getWindowAncestor(this), services, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadPatients();
            ToastNotification.showSuccess(this, "Patient Updated", "Demographics updated in SQLite database.");
        }
    }

    private void handleViewHistory() {
        Patient selected = getSelectedPatient();
        if (selected == null) return;
        new PatientHistoryDialog(SwingUtilities.getWindowAncestor(this), services, selected).setVisible(true);
    }
}
