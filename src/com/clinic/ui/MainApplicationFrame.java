package com.clinic.ui;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Doctor;
import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import com.clinic.ui.animation.Animator;
import com.clinic.ui.animation.ColorInterpolator;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.dialogs.DoctorAvailabilityDialog;
import com.clinic.ui.panels.*;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Main Desktop Application Shell Frame.
 * Features collapsible role-filtered sidebar, header profile dropdown with avatar,
 * live clinic status/clock bar, and PanelFactory-managed workspace panels.
 */
public class MainApplicationFrame extends JFrame {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  •  hh:mm:ss a");

    private final ServiceContainer services;
    private final User currentUser;
    private final UserRole currentRole;
    private final CardLayout cardLayout;
    private final JPanel contentCards;
    private final Map<String, NavButton> navButtons = new HashMap<>();

    private JPanel sidebar;
    private JPanel brandBox;
    private JLabel versionLabel;
    private JLabel liveClockLabel;
    private Timer clockTimer;
    private boolean sidebarCollapsed = false;

    private DashboardHomePanel dashboardPanel;
    private PatientManagementPanel patientPanel;
    private DoctorManagementPanel doctorPanel;
    private AppointmentManagementPanel appointmentPanel;
    private DoctorConsultationPanel consultationPanel;
    private BillingManagementPanel billingPanel;
    private ReportsPanel reportsPanel;

    public MainApplicationFrame(ServiceContainer services, User currentUser) {
        this.services = services;
        this.currentUser = currentUser;
        this.currentRole = currentUser != null ? currentUser.role() : UserRole.RECEPTIONIST;
        this.cardLayout = new CardLayout();
        this.contentCards = new JPanel(cardLayout);

        setTitle(UIBranding.CLINIC_NAME + " - Desktop Workspace");
        setIconImage(IconFactory.getClinicLogo(64).getImage());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(UIBranding.APP_WIDTH, UIBranding.APP_HEIGHT);
        setMinimumSize(new Dimension(1060, 720));

        initComponents();
        setLocationRelativeTo(null);
        startClock();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeColors.BG_LIGHT);

        sidebar = createSidebar();
        root.add(sidebar, BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setOpaque(false);

        mainArea.add(createHeaderBar(), BorderLayout.NORTH);
        buildAuthorizedPanels();
        mainArea.add(contentCards, BorderLayout.CENTER);
        mainArea.add(createStatusFooter(), BorderLayout.SOUTH);

        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);
        showCard("DASHBOARD");
    }

    private void buildAuthorizedPanels() {
        dashboardPanel = (DashboardHomePanel) PanelFactory.createPanel("DASHBOARD", currentUser, services, this::showCard);
        contentCards.add(dashboardPanel, "DASHBOARD");

        switch (currentRole) {
            case DOCTOR -> {
                consultationPanel = (DoctorConsultationPanel) PanelFactory.createPanel("CONSULTATIONS", currentUser, services, this::showCard);
                appointmentPanel = (AppointmentManagementPanel) PanelFactory.createPanel("APPOINTMENTS", currentUser, services, this::showCard);
                contentCards.add(consultationPanel, "CONSULTATIONS");
                contentCards.add(appointmentPanel, "APPOINTMENTS");
            }
            case RECEPTIONIST -> {
                patientPanel = (PatientManagementPanel) PanelFactory.createPanel("PATIENTS", currentUser, services, this::showCard);
                doctorPanel = (DoctorManagementPanel) PanelFactory.createPanel("DOCTORS", currentUser, services, this::showCard);
                appointmentPanel = (AppointmentManagementPanel) PanelFactory.createPanel("APPOINTMENTS", currentUser, services, this::showCard);
                billingPanel = (BillingManagementPanel) PanelFactory.createPanel("BILLING", currentUser, services, this::showCard);
                reportsPanel = (ReportsPanel) PanelFactory.createPanel("REPORTS", currentUser, services, this::showCard);

                contentCards.add(patientPanel, "PATIENTS");
                contentCards.add(doctorPanel, "DOCTORS");
                contentCards.add(appointmentPanel, "APPOINTMENTS");
                contentCards.add(billingPanel, "BILLING");
                contentCards.add(reportsPanel, "REPORTS");
            }
            case ADMINISTRATOR -> {
                doctorPanel = (DoctorManagementPanel) PanelFactory.createPanel("DOCTORS", currentUser, services, this::showCard);
                reportsPanel = (ReportsPanel) PanelFactory.createPanel("REPORTS", currentUser, services, this::showCard);
                contentCards.add(doctorPanel, "DOCTORS");
                contentCards.add(reportsPanel, "REPORTS");
            }
        }
    }

    private JPanel createHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ThemeColors.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.BORDER),
                new EmptyBorder(10, 20, 10, 24)
        ));

        JPanel titleBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleBox.setOpaque(false);

        ModernButton collapseBtn = ModernButton.secondary("☰");
        collapseBtn.setFont(new Font("Segoe UI Symbol", Font.BOLD, 16));
        collapseBtn.setPreferredSize(new Dimension(40, 36));
        collapseBtn.setToolTipText("Toggle Sidebar");
        collapseBtn.addActionListener(e -> toggleSidebar());

        JLabel clinicTitle = new JLabel(" " + UIBranding.CLINIC_NAME, IconFactory.getClinicLogo(28), JLabel.LEFT);
        clinicTitle.setFont(UIStyle.FONT_HEADER);
        clinicTitle.setForeground(ThemeColors.PRIMARY_DARK);

        JLabel tagLabel = new JLabel("|  " + UIBranding.CLINIC_TAGLINE);
        tagLabel.setFont(UIStyle.FONT_SMALL);
        tagLabel.setForeground(ThemeColors.TEXT_MUTED);

        titleBox.add(collapseBtn);
        titleBox.add(clinicTitle);
        titleBox.add(tagLabel);

        JPanel userBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        userBox.setOpaque(false);

        String userDisplay = currentUser != null ? currentUser.fullName() : "Guest";
        ImageIcon userAvatar = IconFactory.getRoleAvatar(currentRole, 26);

        JPopupMenu profileMenu = new JPopupMenu();
        JMenuItem dashItem = new JMenuItem("Dashboard Home");
        dashItem.addActionListener(e -> showCard("DASHBOARD"));
        JMenuItem switchItem = new JMenuItem("Switch Profile");
        switchItem.addActionListener(e -> handleSwitchRole());
        JMenuItem logoutItem = new JMenuItem("Sign Out to Role Portal");
        logoutItem.addActionListener(e -> handleLogoutToRoleSelect());
        profileMenu.add(dashItem);
        profileMenu.add(switchItem);
        profileMenu.addSeparator();
        profileMenu.add(logoutItem);

        ModernButton profileDropdownBtn = ModernButton.secondary(userDisplay + " ▾");
        profileDropdownBtn.setIcon(userAvatar);
        profileDropdownBtn.setIconTextGap(8);
        profileDropdownBtn.addActionListener(e -> profileMenu.show(profileDropdownBtn, 0, profileDropdownBtn.getHeight()));

        ModernButton switchRoleBtn = new ModernButton("Switch Role");
        switchRoleBtn.addActionListener(e -> handleLogoutToRoleSelect());

        userBox.add(profileDropdownBtn);
        userBox.add(switchRoleBtn);

        header.add(titleBox, BorderLayout.WEST);
        header.add(userBox, BorderLayout.EAST);
        return header;
    }

    private JPanel createStatusFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(ThemeColors.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeColors.BORDER),
                new EmptyBorder(6, 20, 6, 24)
        ));

        JLabel dbStatus = new JLabel("● SQLite Database Connected (data/clinic.db)  •  Active Role: " + currentRole.getDisplayName());
        dbStatus.setFont(UIStyle.FONT_SMALL);
        dbStatus.setForeground(ThemeColors.SUCCESS);

        liveClockLabel = new JLabel(LocalDateTime.now().format(CLOCK_FMT));
        liveClockLabel.setFont(UIStyle.FONT_SMALL);
        liveClockLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        footer.add(dbStatus, BorderLayout.WEST);
        footer.add(liveClockLabel, BorderLayout.EAST);
        return footer;
    }

    private void startClock() {
        clockTimer = new Timer(1000, e -> liveClockLabel.setText(LocalDateTime.now().format(CLOCK_FMT)));
        clockTimer.start();
    }

    private JPanel createSidebar() {
        JPanel sb = new JPanel(new BorderLayout());
        sb.setBackground(ThemeColors.SIDEBAR_BG);
        sb.setPreferredSize(new Dimension(250, getHeight()));
        sb.setBorder(new EmptyBorder(22, 14, 20, 14));

        brandBox = new JPanel();
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setOpaque(false);

        JLabel brandName = new JLabel("SHIFA CLINIC DESKTOP");
        brandName.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brandName.setForeground(ThemeColors.PRIMARY_LIGHT);

        JLabel subLabel = new JLabel("Outpatient Management");
        subLabel.setFont(UIStyle.FONT_SMALL);
        subLabel.setForeground(ThemeColors.TEXT_MUTED);

        JPanel badgePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgePanel.setOpaque(false);
        JLabel roleBadge = new JLabel("  " + currentRole.getDisplayName().toUpperCase() + " PORTAL  ");
        roleBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        roleBadge.setOpaque(true);
        roleBadge.setBorder(new EmptyBorder(3, 8, 3, 8));
        roleBadge.setForeground(Color.WHITE);
        roleBadge.setBackground(switch (currentRole) {
            case DOCTOR -> new Color(13, 148, 136);
            case RECEPTIONIST -> new Color(2, 132, 199);
            case ADMINISTRATOR -> new Color(124, 58, 237);
        });
        badgePanel.add(roleBadge);

        brandBox.add(brandName);
        brandBox.add(Box.createVerticalStrut(2));
        brandBox.add(subLabel);
        brandBox.add(Box.createVerticalStrut(8));
        brandBox.add(badgePanel);
        brandBox.add(Box.createVerticalStrut(22));
        sb.add(brandBox, BorderLayout.NORTH);

        JPanel navMenu = new JPanel();
        navMenu.setLayout(new BoxLayout(navMenu, BoxLayout.Y_AXIS));
        navMenu.setOpaque(false);

        addNavButton(navMenu, "DASHBOARD", "Dashboard", IconFactory.getClinicLogo(24));
        switch (currentRole) {
            case DOCTOR -> {
                addNavButton(navMenu, "CONSULTATIONS", "Clinical Workstation", IconFactory.getWorkstationIcon(24));
                addNavButton(navMenu, "APPOINTMENTS", "My Appointments", IconFactory.getAppointmentsIcon(24));
                addNavButton(navMenu, "DOCTOR_AVAILABILITY", "Duty Availability", IconFactory.getDoctorsIcon(24));
            }
            case RECEPTIONIST -> {
                addNavButton(navMenu, "PATIENTS", "Patient Records", IconFactory.getPatientsIcon(24));
                addNavButton(navMenu, "DOCTORS", "Doctor Directory", IconFactory.getDoctorsIcon(24));
                addNavButton(navMenu, "APPOINTMENTS", "Appointment Desk", IconFactory.getAppointmentsIcon(24));
                addNavButton(navMenu, "BILLING", "Billing & Receipts", IconFactory.getBillingIcon(24));
                addNavButton(navMenu, "REPORTS", "Clinic Reports", IconFactory.getReportsIcon(24));
            }
            case ADMINISTRATOR -> {
                addNavButton(navMenu, "DOCTORS", "Doctor Management", IconFactory.getDoctorsIcon(24));
                addNavButton(navMenu, "REPORTS", "Analytics & Revenue", IconFactory.getReportsIcon(24));
            }
        }
        sb.add(navMenu, BorderLayout.CENTER);

        JPanel bottomBox = new JPanel(new BorderLayout());
        bottomBox.setOpaque(false);
        versionLabel = new JLabel("Phase 2 • Full DB Edition");
        versionLabel.setFont(UIStyle.FONT_SMALL);
        versionLabel.setForeground(ThemeColors.TEXT_MUTED);
        bottomBox.add(versionLabel, BorderLayout.SOUTH);
        sb.add(bottomBox, BorderLayout.SOUTH);

        return sb;
    }

    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        sidebar.setPreferredSize(new Dimension(sidebarCollapsed ? 76 : 250, getHeight()));
        brandBox.setVisible(!sidebarCollapsed);
        versionLabel.setVisible(!sidebarCollapsed);
        for (NavButton btn : navButtons.values()) {
            btn.setCompactMode(sidebarCollapsed);
        }
        sidebar.revalidate();
        sidebar.repaint();
    }

    private void addNavButton(JPanel containerPanel, String cardKey, String text, Icon icon) {
        NavButton btn = new NavButton(text, icon);
        btn.addActionListener(e -> showCard(cardKey));
        navButtons.put(cardKey, btn);
        containerPanel.add(btn);
        containerPanel.add(Box.createVerticalStrut(6));
    }

    public void showCard(String cardKey) {
        if ("DOCTOR_AVAILABILITY".equals(cardKey)) {
            openDoctorAvailabilityDialog();
            return;
        }
        cardLayout.show(contentCards, cardKey);
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(cardKey));
        }

        if ("DASHBOARD".equals(cardKey) && dashboardPanel != null) dashboardPanel.refreshStats();
        else if ("PATIENTS".equals(cardKey) && patientPanel != null) patientPanel.loadPatients();
        else if ("DOCTORS".equals(cardKey) && doctorPanel != null) doctorPanel.loadDoctors();
        else if ("APPOINTMENTS".equals(cardKey) && appointmentPanel != null) appointmentPanel.loadAppointments();
        else if ("CONSULTATIONS".equals(cardKey) && consultationPanel != null) consultationPanel.loadDoctorQueue();
        else if ("BILLING".equals(cardKey) && billingPanel != null) billingPanel.loadBills();
        else if ("REPORTS".equals(cardKey) && reportsPanel != null) reportsPanel.runReports();
    }

    private void openDoctorAvailabilityDialog() {
        String docId = currentUser != null && currentUser.linkedDoctorId() != null ? currentUser.linkedDoctorId() : "DOC-101";
        Doctor doc = services.doctorService().findById(docId).orElse(null);
        if (doc == null) return;

        DoctorAvailabilityDialog dialog = new DoctorAvailabilityDialog(this, services, doc);
        dialog.setVisible(true);
        if (dialog.isUpdated()) {
            if (dashboardPanel != null) dashboardPanel.refreshStats();
            if (consultationPanel != null) consultationPanel.refreshDutyButtonLabel();
            ToastNotification.showSuccess(dashboardPanel, "Duty Availability Updated", doc.name() + " status updated.");
        }
    }

    private void handleSwitchRole() {
        if (clockTimer != null) clockTimer.stop();
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame(services, currentRole).setVisible(true));
    }

    private void handleLogoutToRoleSelect() {
        if (clockTimer != null) clockTimer.stop();
        dispose();
        SwingUtilities.invokeLater(() -> new RoleSelectFrame(services).setVisible(true));
    }

    @Override
    public void dispose() {
        if (clockTimer != null) clockTimer.stop();
        super.dispose();
    }

    private static class NavButton extends JButton {
        private final String fullText;
        private boolean isActive = false;
        private float hoverProgress = 0.0f;
        private Timer animTimer;

        public NavButton(String text, Icon icon) {
            super(text);
            this.fullText = text;
            setToolTipText(text);
            if (icon != null) {
                setIcon(icon);
                setIconTextGap(12);
            }
            setFont(UIStyle.FONT_BOLD);
            setForeground(ThemeColors.TEXT_ON_DARK);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(11, 14, 11, 14));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { if (!isActive) animateHover(1.0f); }
                @Override public void mouseExited(MouseEvent e) { if (!isActive) animateHover(0.0f); }
            });
        }

        public void setCompactMode(boolean compact) {
            setText(compact ? "" : fullText);
            setHorizontalAlignment(compact ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(new EmptyBorder(11, compact ? 0 : 14, 11, compact ? 0 : 14));
        }

        private void animateHover(float target) {
            if (animTimer != null && animTimer.isRunning()) animTimer.stop();
            final float start = hoverProgress;
            final float delta = target - start;
            animTimer = Animator.animate(130, Animator.Easing.EASE_OUT_QUAD, p -> {
                hoverProgress = start + delta * p;
                repaint();
            });
        }

        public void setActive(boolean active) {
            this.isActive = active;
            this.hoverProgress = active ? 1.0f : 0.0f;
            setForeground(active ? Color.WHITE : ThemeColors.TEXT_ON_DARK);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isActive) {
                g2.setColor(ThemeColors.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            } else if (hoverProgress > 0.02f) {
                g2.setColor(ColorInterpolator.blend(ThemeColors.SIDEBAR_BG, ThemeColors.SIDEBAR_HOVER, hoverProgress));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
