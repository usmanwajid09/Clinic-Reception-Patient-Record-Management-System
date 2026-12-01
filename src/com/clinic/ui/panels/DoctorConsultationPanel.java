package com.clinic.ui.panels;

import com.clinic.di.ServiceContainer;
import com.clinic.model.*;
import com.clinic.model.enums.AppointmentStatus;
import com.clinic.patterns.AppointmentQueueIterator;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.service.ClinicWorkflowFacade;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.dialogs.DoctorAvailabilityDialog;
import com.clinic.ui.dialogs.PatientHistoryDialog;
import com.clinic.ui.dialogs.PrescriptionItemDialog;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Doctor Clinical Workstation & Electronic Prescription Panel (FR17-FR23).
 * Uses AppointmentQueueIterator for token-ordered traversal and ClinicWorkflowFacade for atomic finalization.
 */
public class DoctorConsultationPanel extends JPanel {
    private final ServiceContainer services;
    private final User currentUser;

    private String currentDoctorId = "DOC-101";
    private Appointment activeAppointment;
    private Patient activePatient;
    private final List<PrescriptionItem> currentRxItems = new ArrayList<>();

    private JLabel doctorSessionBadge;
    private ModernButton dutyStatusBtn;
    private ModernButton nextPatientBtn;
    private DefaultListModel<Appointment> queueListModel;
    private JList<Appointment> queueList;
    private JLabel emptyQueueLabel;

    private JLabel patientBannerLabel;
    private ModernButton viewHistoryBtn;
    private JTextArea symptomsArea;
    private JTextField diagnosisField;
    private JTextArea notesArea;

    private JTable rxTable;
    private EntityTableModelAdapter<PrescriptionItem> rxTableModel;
    private ModernButton addRxBtn;
    private ModernButton removeRxBtn;
    private ModernButton finalizeBtn;
    private JLabel lockStatusBadge;

    public DoctorConsultationPanel(ServiceContainer services, User currentUser) {
        this.services = services;
        this.currentUser = currentUser;
        if (currentUser != null && currentUser.linkedDoctorId() != null) {
            this.currentDoctorId = currentUser.linkedDoctorId();
        }

        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        loadDoctorQueue();

        services.eventBus().subscribe(topic -> {
            if (ClinicEventBus.TOPIC_APPOINTMENTS.equals(topic) || ClinicEventBus.TOPIC_DOCTORS.equals(topic)) {
                SwingUtilities.invokeLater(() -> {
                    refreshDutyButtonLabel();
                    loadDoctorQueue();
                });
            }
        });
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(16, 0));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Doctor Clinical Workstation & Consultation Station", IconFactory.getWorkstationIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Inspect daily queue, examine patient history, enter diagnosis notes, and compose prescriptions");
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel doctorContextPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        doctorContextPanel.setOpaque(false);

        doctorSessionBadge = new JLabel();
        doctorSessionBadge.setIcon(IconFactory.getDoctorsIcon(24));
        doctorSessionBadge.setIconTextGap(8);
        doctorSessionBadge.setFont(UIStyle.FONT_BOLD);
        doctorSessionBadge.setForeground(ThemeColors.PRIMARY_DARK);

        Doctor doc = services.doctorService().findById(currentDoctorId).orElse(null);
        String docDisplay = doc != null ? doc.name() + " (" + doc.specialization() + ")" : (currentUser != null ? currentUser.fullName() : "Doctor Session");
        doctorSessionBadge.setText("Clinician: " + docDisplay);

        dutyStatusBtn = ModernButton.secondary("Duty Availability");
        dutyStatusBtn.addActionListener(e -> handleToggleOwnAvailability());
        refreshDutyButtonLabel();

        doctorContextPanel.add(doctorSessionBadge);
        doctorContextPanel.add(dutyStatusBtn);

        topPanel.add(titlePanel, BorderLayout.WEST);
        topPanel.add(doctorContextPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(340);
        splitPane.setBorder(null);
        splitPane.setOpaque(false);

        // Left: Patient Queue + Iterator Navigation
        JPanel leftQueueCard = UIStyle.createCard();
        leftQueueCard.setLayout(new BorderLayout(0, 10));

        JPanel queueHeader = new JPanel(new BorderLayout());
        queueHeader.setOpaque(false);
        JLabel queueTitle = new JLabel("Today's Patient Queue:");
        queueTitle.setFont(UIStyle.FONT_HEADER);
        queueTitle.setForeground(ThemeColors.TEXT_PRIMARY);

        nextPatientBtn = new ModernButton("Next Patient →");
        nextPatientBtn.setFont(UIStyle.FONT_SMALL);
        nextPatientBtn.addActionListener(e -> selectNextScheduledPatient());

        queueHeader.add(queueTitle, BorderLayout.WEST);
        queueHeader.add(nextPatientBtn, BorderLayout.EAST);
        leftQueueCard.add(queueHeader, BorderLayout.NORTH);

        queueListModel = new DefaultListModel<>();
        queueList = new JList<>(queueListModel);
        queueList.setFont(UIStyle.FONT_REGULAR);
        queueList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queueList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Appointment app) {
                    setText(app.toString());
                    setBorder(new EmptyBorder(8, 8, 8, 8));
                    if (!isSelected) {
                        setForeground(app.status() == AppointmentStatus.COMPLETED ? ThemeColors.SUCCESS : ThemeColors.TEXT_PRIMARY);
                    }
                }
                return this;
            }
        });
        queueList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onQueueSelectionChanged();
            }
        });

        emptyQueueLabel = new JLabel("No appointments scheduled for today.", IconFactory.getEmptyQueueIllustration(140, 110), SwingConstants.CENTER);
        emptyQueueLabel.setHorizontalTextPosition(SwingConstants.CENTER);
        emptyQueueLabel.setVerticalTextPosition(SwingConstants.BOTTOM);
        emptyQueueLabel.setFont(UIStyle.FONT_SMALL);
        emptyQueueLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        JScrollPane queueScroll = new JScrollPane(queueList);
        queueScroll.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        leftQueueCard.add(queueScroll, BorderLayout.CENTER);

        // Right: Consultation + Prescription Workspace
        JPanel rightWorkspace = new JPanel(new BorderLayout(0, 12));
        rightWorkspace.setOpaque(false);
        rightWorkspace.setBorder(new EmptyBorder(0, 14, 0, 0));

        JPanel patientBar = UIStyle.createCard();
        patientBar.setLayout(new BorderLayout(12, 0));
        patientBannerLabel = new JLabel("Select a patient from the queue to open their medical record.");
        patientBannerLabel.setFont(UIStyle.FONT_HEADER);
        patientBannerLabel.setForeground(ThemeColors.PRIMARY_DARK);

        JPanel barRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barRight.setOpaque(false);
        lockStatusBadge = new JLabel("");
        lockStatusBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lockStatusBadge.setOpaque(true);
        lockStatusBadge.setVisible(false);

        viewHistoryBtn = ModernButton.secondary("Examine Patient History");
        viewHistoryBtn.setEnabled(false);
        viewHistoryBtn.addActionListener(e -> {
            if (activePatient != null) {
                new PatientHistoryDialog(SwingUtilities.getWindowAncestor(this), services, activePatient).setVisible(true);
            }
        });
        barRight.add(lockStatusBadge);
        barRight.add(viewHistoryBtn);

        patientBar.add(patientBannerLabel, BorderLayout.CENTER);
        patientBar.add(barRight, BorderLayout.EAST);
        rightWorkspace.add(patientBar, BorderLayout.NORTH);

        JPanel editorGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        editorGrid.setOpaque(false);

        // Clinical Notes Card
        JPanel notesCard = UIStyle.createCard();
        notesCard.setLayout(new BoxLayout(notesCard, BoxLayout.Y_AXIS));
        JLabel clinicalHdr = new JLabel("Clinical Assessment (FR18)");
        clinicalHdr.setFont(UIStyle.FONT_HEADER);
        clinicalHdr.setAlignmentX(Component.LEFT_ALIGNMENT);

        symptomsArea = new JTextArea(4, 20);
        symptomsArea.setLineWrap(true);
        symptomsArea.setWrapStyleWord(true);
        symptomsArea.setFont(UIStyle.FONT_REGULAR);

        diagnosisField = UIStyle.createStyledTextField(20);
        diagnosisField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        diagnosisField.setAlignmentX(Component.LEFT_ALIGNMENT);

        notesArea = new JTextArea(4, 20);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setFont(UIStyle.FONT_REGULAR);

        notesCard.add(clinicalHdr);
        notesCard.add(Box.createVerticalStrut(10));
        notesCard.add(makeFieldLabel("Presenting Symptoms *:"));
        notesCard.add(new JScrollPane(symptomsArea));
        notesCard.add(Box.createVerticalStrut(10));
        notesCard.add(makeFieldLabel("Primary Diagnosis *:"));
        notesCard.add(diagnosisField);
        notesCard.add(Box.createVerticalStrut(10));
        notesCard.add(makeFieldLabel("Doctor's Clinical Notes:"));
        notesCard.add(new JScrollPane(notesArea));

        // Electronic Prescription Card
        JPanel rxCard = UIStyle.createCard();
        rxCard.setLayout(new BorderLayout(0, 10));
        JLabel rxHdr = new JLabel("Electronic Prescription (FR19-FR21)");
        rxHdr.setFont(UIStyle.FONT_HEADER);
        rxCard.add(rxHdr, BorderLayout.NORTH);

        String[] rxCols = {"Medicine", "Dosage", "Frequency", "Duration", "Instructions"};
        rxTableModel = new EntityTableModelAdapter<>(rxCols, item -> new Object[]{
                item.medicineName(), item.dosage(), item.frequency(), item.duration(), item.instructions()
        });
        rxTable = new JTable(rxTableModel);
        UIStyle.styleTable(rxTable);
        rxCard.add(new JScrollPane(rxTable), BorderLayout.CENTER);

        JPanel rxActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rxActions.setOpaque(false);
        removeRxBtn = ModernButton.secondary("Remove");
        removeRxBtn.addActionListener(e -> {
            int row = rxTable.getSelectedRow();
            if (row >= 0) {
                currentRxItems.remove(row);
                rxTableModel.setRows(currentRxItems);
            }
        });
        addRxBtn = ModernButton.secondary("+ Add Medicine");
        addRxBtn.addActionListener(e -> {
            PrescriptionItemDialog dlg = new PrescriptionItemDialog(SwingUtilities.getWindowAncestor(this));
            dlg.setVisible(true);
            if (dlg.getCreatedItem() != null) {
                currentRxItems.add(dlg.getCreatedItem());
                rxTableModel.setRows(currentRxItems);
            }
        });
        finalizeBtn = ModernButton.success("Finalize & Lock Consultation");
        finalizeBtn.addActionListener(e -> handleFinalizeConsultation());

        rxActions.add(removeRxBtn);
        rxActions.add(addRxBtn);
        rxActions.add(finalizeBtn);
        rxCard.add(rxActions, BorderLayout.SOUTH);

        editorGrid.add(notesCard);
        editorGrid.add(rxCard);
        rightWorkspace.add(editorGrid, BorderLayout.CENTER);

        splitPane.setLeftComponent(leftQueueCard);
        splitPane.setRightComponent(rightWorkspace);
        add(splitPane, BorderLayout.CENTER);

        applyLockState(true);
    }

    private JLabel makeFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIStyle.FONT_BOLD);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    public void refreshDutyButtonLabel() {
        Doctor doc = services.doctorService().findById(currentDoctorId).orElse(null);
        if (doc != null && dutyStatusBtn != null) {
            dutyStatusBtn.setText("Duty: " + doc.availabilityStatus().getLabel());
        }
    }

    private void handleToggleOwnAvailability() {
        Doctor doc = services.doctorService().findById(currentDoctorId).orElse(null);
        if (doc == null) return;
        DoctorAvailabilityDialog dlg = new DoctorAvailabilityDialog(SwingUtilities.getWindowAncestor(this), services, doc);
        dlg.setVisible(true);
        if (dlg.isUpdated()) {
            refreshDutyButtonLabel();
            ToastNotification.showSuccess(this, "Duty Availability Updated", "Clinician duty status saved.");
        }
    }

    public void loadDoctorQueue() {
        String selectedId = activeAppointment != null ? activeAppointment.apptId() : null;
        queueListModel.clear();
        AppointmentQueueIterator iterator = services.appointmentService().getDoctorQueueIterator(currentDoctorId, LocalDate.now(), false);
        int restoreIndex = -1;
        int idx = 0;
        for (Appointment a : iterator) {
            queueListModel.addElement(a);
            if (a.apptId().equals(selectedId)) {
                restoreIndex = idx;
            }
            idx++;
        }
        if (restoreIndex >= 0) {
            queueList.setSelectedIndex(restoreIndex);
        } else if (!queueListModel.isEmpty()) {
            queueList.setSelectedIndex(0);
        }
    }

    private void selectNextScheduledPatient() {
        AppointmentQueueIterator scheduledIter = services.appointmentService().getDoctorQueueIterator(currentDoctorId, LocalDate.now(), true);
        if (!scheduledIter.hasNext()) {
            ToastNotification.showInfo(this, "Queue Complete", "No pending scheduled patients remain in today's queue.");
            return;
        }
        Appointment next = scheduledIter.next();
        for (int i = 0; i < queueListModel.size(); i++) {
            if (queueListModel.get(i).apptId().equals(next.apptId())) {
                queueList.setSelectedIndex(i);
                break;
            }
        }
    }

    private void onQueueSelectionChanged() {
        activeAppointment = queueList.getSelectedValue();
        if (activeAppointment == null) {
            activePatient = null;
            viewHistoryBtn.setEnabled(false);
            applyLockState(true);
            return;
        }
        activePatient = services.patientService().findById(activeAppointment.patientId()).orElse(null);
        viewHistoryBtn.setEnabled(activePatient != null);
        String pInfo = activePatient != null
                ? activePatient.name() + " (" + activePatient.id() + ") • " + activePatient.gender() + " • DOB: " + activePatient.dob()
                : activeAppointment.patientName();
        patientBannerLabel.setText("Active Encounter: " + pInfo);

        Consultation existing = services.consultationService().findByAppointmentId(activeAppointment.apptId()).orElse(null);
        currentRxItems.clear();
        if (existing != null) {
            symptomsArea.setText(existing.symptoms());
            diagnosisField.setText(existing.diagnosis());
            notesArea.setText(existing.clinicalNotes());
            currentRxItems.addAll(existing.prescriptionItems());
            applyLockState(existing.isLocked());
        } else {
            symptomsArea.setText("");
            diagnosisField.setText("");
            notesArea.setText("");
            applyLockState(activeAppointment.status() != AppointmentStatus.SCHEDULED);
        }
        rxTableModel.setRows(currentRxItems);
    }

    private void handleFinalizeConsultation() {
        if (activeAppointment == null) return;
        try {
            ClinicWorkflowFacade.FinalizationResult result = services.workflowFacade().finalizeConsultationAndGenerateBill(
                    activeAppointment.apptId(),
                    currentDoctorId,
                    symptomsArea.getText(),
                    diagnosisField.getText(),
                    notesArea.getText(),
                    currentRxItems
            );
            applyLockState(true);
            loadDoctorQueue();
            ToastNotification.showSuccess(this, "Consultation Locked",
                    "Record finalized & Bill " + result.generatedBill().billId() + " sent to Cashier.");
        } catch (ValidationException ex) {
            ToastNotification.showWarning(this, "Validation / Immutability", ex.getMessage());
        }
    }

    private void applyLockState(boolean locked) {
        symptomsArea.setEditable(!locked);
        diagnosisField.setEditable(!locked);
        notesArea.setEditable(!locked);
        addRxBtn.setEnabled(!locked && activeAppointment != null);
        removeRxBtn.setEnabled(!locked && activeAppointment != null);
        finalizeBtn.setEnabled(!locked && activeAppointment != null);

        if (activeAppointment != null && locked) {
            lockStatusBadge.setText("  ● LOCKED - COMPLETED  ");
            lockStatusBadge.setBackground(new Color(236, 253, 245));
            lockStatusBadge.setForeground(ThemeColors.SUCCESS);
            lockStatusBadge.setBorder(new EmptyBorder(4, 10, 4, 10));
            lockStatusBadge.setVisible(true);
        } else {
            lockStatusBadge.setVisible(false);
        }
    }
}
