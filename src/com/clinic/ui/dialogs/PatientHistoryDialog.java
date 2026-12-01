package com.clinic.ui.dialogs;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Patient;
import com.clinic.model.VisitHistoryRecord;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Modal Dialog displaying chronological Patient Medical Visit History from SQLite (FR4).
 */
public class PatientHistoryDialog extends JDialog {
    public PatientHistoryDialog(Window owner, ServiceContainer services, Patient patient) {
        super(owner, "Medical Visit History - " + patient.name(), ModalityType.APPLICATION_MODAL);
        setSize(860, 480);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Patient Visit History: " + patient.name() + " (" + patient.id() + ")");
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        JLabel sub = new JLabel("DOB: " + patient.dob() + "  |  Gender: " + patient.gender() + "  |  Phone: " + patient.phone());
        sub.setFont(UIStyle.FONT_SMALL);
        sub.setForeground(ThemeColors.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        String[] cols = {"Date & Time", "Clinician", "Department", "Symptoms", "Diagnosis", "Prescription Summary"};
        EntityTableModelAdapter<VisitHistoryRecord> model = new EntityTableModelAdapter<>(cols, r -> new Object[]{
                r.dateTime(), r.doctorName(), r.department(), r.symptoms(), r.diagnosis(), r.rxSummary()
        });
        List<VisitHistoryRecord> records = services.consultationService().getPatientVisitHistory(patient.id());
        model.setRows(records);

        JTable table = new JTable(model);
        UIStyle.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        root.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        ModernButton closeBtn = ModernButton.secondary("Close");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
