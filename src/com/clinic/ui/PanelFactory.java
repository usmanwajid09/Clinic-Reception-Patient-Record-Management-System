package com.clinic.ui;

import com.clinic.di.ServiceContainer;
import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import com.clinic.ui.panels.*;

import javax.swing.*;
import java.util.function.Consumer;

/**
 * GoF Factory Method Pattern: Encapsulates role-authorized Swing workspace panel creation.
 */
public final class PanelFactory {
    private PanelFactory() {}

    public static JPanel createPanel(String key, User user, ServiceContainer services, Consumer<String> navigator) {
        UserRole role = user != null ? user.role() : UserRole.RECEPTIONIST;
        return switch (key) {
            case "DASHBOARD" -> new DashboardHomePanel(services, user, navigator);
            case "PATIENTS" -> new PatientManagementPanel(services, role);
            case "DOCTORS" -> new DoctorManagementPanel(services, role);
            case "APPOINTMENTS" -> new AppointmentManagementPanel(services, user);
            case "CONSULTATIONS" -> new DoctorConsultationPanel(services, user);
            case "BILLING" -> new BillingManagementPanel(services);
            case "REPORTS" -> new ReportsPanel(services, role);
            default -> throw new IllegalArgumentException("Unknown workspace panel key: " + key);
        };
    }
}
