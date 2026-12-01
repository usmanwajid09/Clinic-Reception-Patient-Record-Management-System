package com.clinic;

import com.clinic.di.ServiceContainer;
import com.clinic.ui.RoleSelectFrame;
import com.clinic.ui.theme.ThemeManager;

import javax.swing.*;

/**
 * Desktop Application Entry Point for Clinic Reception & Patient Record Management System.
 */
public class Main {
    public static void main(String[] args) {
        ThemeManager.initialize();
        ServiceContainer services = ServiceContainer.createDefault();

        SwingUtilities.invokeLater(() -> {
            RoleSelectFrame roleSelectFrame = new RoleSelectFrame(services);
            roleSelectFrame.setVisible(true);
        });
    }
}
