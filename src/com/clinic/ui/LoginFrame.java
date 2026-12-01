package com.clinic.ui;

import com.clinic.di.ServiceContainer;
import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Split-Pane Role-Scoped Sign-In Frame backed by SQLite AuthService & PasswordHasher.
 */
public class LoginFrame extends JFrame {
    private final ServiceContainer services;
    private final UserRole selectedRole;
    private JComboBox<User> profileCombo;
    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginFrame(ServiceContainer services, UserRole selectedRole) {
        this.services = services;
        this.selectedRole = selectedRole != null ? selectedRole : UserRole.RECEPTIONIST;

        setTitle(UIBranding.CLINIC_NAME + " - " + this.selectedRole.getDisplayName() + " Login");
        setIconImage(IconFactory.getClinicLogo(64).getImage());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        initComponents();
        pack();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(ThemeColors.BG_LIGHT);

        // Left Branded Hero Visual Panel
        JPanel leftHero = new JPanel(new BorderLayout(0, 16));
        leftHero.setBackground(ThemeColors.SIDEBAR_BG);
        leftHero.setBorder(new EmptyBorder(28, 28, 28, 28));
        leftHero.setPreferredSize(new Dimension(380, 510));

        JPanel brandHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandHeader.setOpaque(false);
        JLabel clinicLbl = new JLabel("Shifa Clinic", IconFactory.getClinicLogo(32), SwingConstants.LEFT);
        clinicLbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        clinicLbl.setForeground(Color.WHITE);
        brandHeader.add(clinicLbl);

        JLabel heroImg = new JLabel(IconFactory.getHeroBanner(324, 210));
        heroImg.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel heroInfo = new JPanel();
        heroInfo.setLayout(new BoxLayout(heroInfo, BoxLayout.Y_AXIS));
        heroInfo.setOpaque(false);

        JLabel portalTitle = new JLabel(selectedRole.getDisplayName() + " Portal");
        portalTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        portalTitle.setForeground(Color.WHITE);

        JTextArea portalDesc = new JTextArea(selectedRole.getDescription() + "\n\nProtected by role-based access control & SQLite persistent storage.");
        portalDesc.setFont(UIStyle.FONT_SMALL);
        portalDesc.setForeground(new Color(203, 213, 225));
        portalDesc.setLineWrap(true);
        portalDesc.setWrapStyleWord(true);
        portalDesc.setEditable(false);
        portalDesc.setOpaque(false);

        heroInfo.add(portalTitle);
        heroInfo.add(Box.createVerticalStrut(8));
        heroInfo.add(portalDesc);

        leftHero.add(brandHeader, BorderLayout.NORTH);
        leftHero.add(heroImg, BorderLayout.CENTER);
        leftHero.add(heroInfo, BorderLayout.SOUTH);

        // Right Sign-In Form
        JPanel rightPanel = new JPanel(new BorderLayout(0, 16));
        rightPanel.setBackground(ThemeColors.BG_LIGHT);
        rightPanel.setBorder(new EmptyBorder(24, 34, 28, 34));
        rightPanel.setPreferredSize(new Dimension(450, 510));

        JPanel navBar = new JPanel(new BorderLayout());
        navBar.setOpaque(false);

        ModernButton backBtn = ModernButton.secondary("← Back to Role Selection");
        backBtn.setFont(UIStyle.FONT_SMALL);
        backBtn.addActionListener(e -> handleBack());
        navBar.add(backBtn, BorderLayout.WEST);

        JLabel rolePill = new JLabel("  " + selectedRole.getDisplayName().toUpperCase() + "  ");
        rolePill.setFont(new Font("Segoe UI", Font.BOLD, 11));
        rolePill.setOpaque(true);
        rolePill.setForeground(Color.WHITE);
        rolePill.setBorder(new EmptyBorder(5, 10, 5, 10));
        rolePill.setBackground(resolveRoleColor(selectedRole));
        navBar.add(rolePill, BorderLayout.EAST);

        JPanel avatarHeader = new JPanel();
        avatarHeader.setLayout(new BoxLayout(avatarHeader, BoxLayout.Y_AXIS));
        avatarHeader.setOpaque(false);

        JLabel avatarLbl = new JLabel(IconFactory.getRoleAvatar(selectedRole, 64));
        avatarLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel signInLbl = new JLabel("Staff Authentication");
        signInLbl.setFont(UIStyle.FONT_TITLE);
        signInLbl.setForeground(ThemeColors.PRIMARY_DARK);
        signInLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        avatarHeader.add(navBar);
        avatarHeader.add(Box.createVerticalStrut(14));
        avatarHeader.add(avatarLbl);
        avatarHeader.add(Box.createVerticalStrut(8));
        avatarHeader.add(signInLbl);

        JPanel card = UIStyle.createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel profileLbl = new JLabel("Quick Demo Profile:");
        profileLbl.setFont(UIStyle.FONT_BOLD);
        profileLbl.setForeground(ThemeColors.TEXT_PRIMARY);
        profileLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<User> roleUsers = services.authService().getUsersByRole(selectedRole);
        profileCombo = new JComboBox<>(roleUsers.toArray(new User[0]));
        profileCombo.setFont(UIStyle.FONT_REGULAR);
        profileCombo.setBackground(Color.WHITE);
        profileCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        profileCombo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLbl = new JLabel("Username:");
        userLbl.setFont(UIStyle.FONT_BOLD);
        userLbl.setForeground(ThemeColors.TEXT_PRIMARY);
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField = UIStyle.createStyledTextField(22);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLbl = new JLabel("Password (default: clinic123):");
        passLbl.setFont(UIStyle.FONT_BOLD);
        passLbl.setForeground(ThemeColors.TEXT_PRIMARY);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField = new JPasswordField("clinic123");
        passwordField.setFont(UIStyle.FONT_REGULAR);
        passwordField.setBorder(UIStyle.createInputBorder());
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);

        profileCombo.addActionListener(e -> syncSelectedProfileFields());
        syncSelectedProfileFields();

        card.add(profileLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(profileCombo);
        card.add(Box.createVerticalStrut(10));
        card.add(userLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(10));
        card.add(passLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(passwordField);

        ModernButton loginBtn = new ModernButton("Sign In & Launch Workspace →", resolveRoleColor(selectedRole), resolveRoleColor(selectedRole).darker(), Color.WHITE);
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginBtn.setPreferredSize(new Dimension(0, 44));
        loginBtn.addActionListener(e -> handleLogin());

        rightPanel.add(avatarHeader, BorderLayout.NORTH);
        rightPanel.add(card, BorderLayout.CENTER);
        rightPanel.add(loginBtn, BorderLayout.SOUTH);

        root.add(leftHero, BorderLayout.WEST);
        root.add(rightPanel, BorderLayout.CENTER);

        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
    }

    private void syncSelectedProfileFields() {
        User selected = (User) profileCombo.getSelectedItem();
        if (selected != null) {
            usernameField.setText(selected.username());
            passwordField.setText("clinic123");
        }
    }

    private Color resolveRoleColor(UserRole role) {
        return switch (role) {
            case RECEPTIONIST -> ThemeColors.ACCENT;
            case DOCTOR -> ThemeColors.PRIMARY;
            case ADMINISTRATOR -> new Color(124, 58, 237);
        };
    }

    private void handleBack() {
        dispose();
        SwingUtilities.invokeLater(() -> new RoleSelectFrame(services).setVisible(true));
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        try {
            User authenticated = services.authService().authenticate(username, password, selectedRole);
            dispose();
            SwingUtilities.invokeLater(() -> {
                MainApplicationFrame mainFrame = new MainApplicationFrame(services, authenticated);
                mainFrame.setVisible(true);
            });
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Authentication Failed", JOptionPane.WARNING_MESSAGE);
        }
    }
}
