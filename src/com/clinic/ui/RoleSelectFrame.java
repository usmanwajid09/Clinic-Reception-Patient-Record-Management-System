package com.clinic.ui;

import com.clinic.di.ServiceContainer;
import com.clinic.model.enums.UserRole;
import com.clinic.ui.animation.ColorInterpolator;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Role Selection Portal Frame (Desktop Swing UI).
 * Presents dedicated role entry cards with custom healthcare portraits for Receptionist, Doctor, and Administrator.
 */
public class RoleSelectFrame extends JFrame {
    private final ServiceContainer services;

    public RoleSelectFrame(ServiceContainer services) {
        this.services = services;
        setTitle(UIBranding.CLINIC_NAME + " - Select Role");
        setIconImage(IconFactory.getClinicLogo(64).getImage());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 610);
        setMinimumSize(new Dimension(920, 540));
        setResizable(false);

        initComponents();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 24));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(32, 44, 28, 44));

        // Header Section
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel logo = new JLabel(IconFactory.getClinicLogo(64));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel clinicTitle = new JLabel(UIBranding.CLINIC_NAME);
        clinicTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        clinicTitle.setForeground(ThemeColors.PRIMARY_DARK);
        clinicTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel selectPrompt = new JLabel("Select Your Role to Access Desktop Workspace");
        selectPrompt.setFont(UIStyle.FONT_HEADER);
        selectPrompt.setForeground(ThemeColors.TEXT_SECONDARY);
        selectPrompt.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(logo);
        header.add(Box.createVerticalStrut(8));
        header.add(clinicTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(selectPrompt);

        root.add(header, BorderLayout.NORTH);

        // 3 Role Cards Grid
        JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 24, 0));
        cardsGrid.setOpaque(false);

        cardsGrid.add(new RoleCard(
                UserRole.RECEPTIONIST,
                "Receptionist",
                "Manage walk-in patient intake, doctor availability, booking tokens, and cashier billing.",
                IconFactory.getRoleAvatar(UserRole.RECEPTIONIST, 76),
                ThemeColors.ACCENT,
                "Continue as Receptionist"
        ));

        cardsGrid.add(new RoleCard(
                UserRole.DOCTOR,
                "Doctor / Clinician",
                "Review assigned daily patient queue, examine history, record diagnoses, and issue Rx.",
                IconFactory.getRoleAvatar(UserRole.DOCTOR, 76),
                ThemeColors.PRIMARY,
                "Continue as Doctor"
        ));

        cardsGrid.add(new RoleCard(
                UserRole.ADMINISTRATOR,
                "Administrator",
                "Configure doctor profiles, consultation slots, and review clinic performance analytics.",
                IconFactory.getRoleAvatar(UserRole.ADMINISTRATOR, 76),
                new Color(124, 58, 237),
                "Continue as Admin"
        ));

        root.add(cardsGrid, BorderLayout.CENTER);

        JLabel footerLabel = new JLabel(UIBranding.CLINIC_ADDRESS + "   |   " + UIBranding.CLINIC_CONTACT + "   |   SQLite DB Connected", SwingConstants.CENTER);
        footerLabel.setFont(UIStyle.FONT_SMALL);
        footerLabel.setForeground(ThemeColors.TEXT_MUTED);
        root.add(footerLabel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void openLoginForRole(UserRole role) {
        dispose();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(services, role);
            loginFrame.setVisible(true);
        });
    }

    private class RoleCard extends JPanel {
        private final Color accent;
        private float hoverProgress = 0.0f;
        private Timer animTimer;

        public RoleCard(UserRole role, String title, String description, Icon avatarIcon, Color accent, String buttonLabel) {
            this.accent = accent;
            setOpaque(false);
            setLayout(new BorderLayout(0, 14));
            setBorder(new EmptyBorder(24, 22, 24, 22));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            JPanel topBox = new JPanel();
            topBox.setLayout(new BoxLayout(topBox, BoxLayout.Y_AXIS));
            topBox.setOpaque(false);

            JLabel avatarLbl = new JLabel(avatarIcon);
            avatarLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel titleLbl = new JLabel(title);
            titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
            titleLbl.setForeground(ThemeColors.TEXT_PRIMARY);
            titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

            topBox.add(avatarLbl);
            topBox.add(Box.createVerticalStrut(12));
            topBox.add(titleLbl);

            JTextArea descArea = new JTextArea(description);
            descArea.setFont(UIStyle.FONT_REGULAR);
            descArea.setForeground(ThemeColors.TEXT_SECONDARY);
            descArea.setLineWrap(true);
            descArea.setWrapStyleWord(true);
            descArea.setEditable(false);
            descArea.setOpaque(false);
            descArea.setFocusable(false);

            ModernButton actionBtn = new ModernButton(buttonLabel, accent, accent.darker(), Color.WHITE);
            actionBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
            actionBtn.setPreferredSize(new Dimension(0, 40));
            actionBtn.addActionListener(e -> openLoginForRole(role));

            add(topBox, BorderLayout.NORTH);
            add(descArea, BorderLayout.CENTER);
            add(actionBtn, BorderLayout.SOUTH);

            MouseAdapter hoverListener = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { animateHover(1.0f); }
                @Override
                public void mouseExited(MouseEvent e) { animateHover(0.0f); }
                @Override
                public void mouseClicked(MouseEvent e) { openLoginForRole(role); }
            };
            addMouseListener(hoverListener);
            descArea.addMouseListener(hoverListener);
        }

        private void animateHover(float target) {
            if (animTimer != null && animTimer.isRunning()) animTimer.stop();
            float start = hoverProgress;
            long startTime = System.currentTimeMillis();
            int duration = 140;

            animTimer = new Timer(16, e -> {
                float p = Math.min(1.0f, (System.currentTimeMillis() - startTime) / (float) duration);
                hoverProgress = start + (target - start) * p;
                repaint();
                if (p >= 1.0f) ((Timer) e.getSource()).stop();
            });
            animTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            int shadowAlpha = (int) (10 + hoverProgress * 22);
            g2.setColor(new Color(15, 23, 42, shadowAlpha));
            g2.fillRoundRect(3, 4, w - 6, h - 5, 16, 16);

            g2.setColor(ThemeColors.SURFACE);
            g2.fillRoundRect(2, 2, w - 4, h - 6, 14, 14);

            g2.setColor(accent);
            g2.fillRoundRect(2, 2, w - 4, 6, 14, 14);

            Color borderCol = ColorInterpolator.blend(ThemeColors.BORDER, accent, hoverProgress);
            g2.setColor(borderCol);
            g2.setStroke(new BasicStroke(1.2f + hoverProgress * 0.8f));
            g2.drawRoundRect(2, 2, w - 5, h - 7, 14, 14);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
