package com.clinic;

import com.clinic.config.AppConfig;
import com.clinic.db.DatabaseManager;
import com.clinic.di.ServiceContainer;
import com.clinic.model.*;
import com.clinic.model.enums.*;
import com.clinic.patterns.AppointmentQueueIterator;
import com.clinic.patterns.CsvReportExportStrategy;
import com.clinic.patterns.ReceiptPrinterAdapter;
import com.clinic.service.ClinicWorkflowFacade;
import com.clinic.ui.LoginFrame;
import com.clinic.ui.MainApplicationFrame;
import com.clinic.ui.RoleSelectFrame;
import com.clinic.ui.theme.ThemeManager;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * End-to-End Automated Backend, Persistence & Swing UI Smoke Verification Suite.
 */
public final class BackendVerificationTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        File tempDb = Files.createTempFile("clinic_verify_", ".db").toFile();
        tempDb.deleteOnExit();
        String jdbcUrl = "jdbc:sqlite:" + tempDb.getAbsolutePath();

        System.out.println("=== Running Clinic Backend & Persistence Verification Suite ===");
        DatabaseManager db = DatabaseManager.createForUrl(jdbcUrl);
        ServiceContainer services = new ServiceContainer(db);

        testAuthAndRbac(services);
        Patient createdPatient = testPatientsFr1ToFr5(services);
        Doctor createdDoctor = testDoctorsFr6ToFr10(services);
        Appointment bookedAppt = testAppointmentsFr11ToFr16(services, createdPatient, createdDoctor);
        ClinicWorkflowFacade.FinalizationResult finResult = testConsultationFr17ToFr23(services, bookedAppt);
        testBillingFr24ToFr26(services, finResult.generatedBill());
        testReportsFr27ToFr30(services, createdPatient);
        testPersistenceAcrossReconnect(jdbcUrl, createdPatient.id(), finResult.generatedBill().billId());
        testSwingUiInstantiation(services);

        System.out.println("=== ALL " + passed + " VERIFICATION CHECKS PASSED ===");
        System.exit(0);
    }

    private static void testAuthAndRbac(ServiceContainer services) {
        User rec = services.authService().authenticate("reception", "clinic123", UserRole.RECEPTIONIST);
        assertTrue(rec.role() == UserRole.RECEPTIONIST, "Receptionist login");
        assertThrows(ValidationException.class,
                () -> services.authService().authenticate("reception", "wrongpass", UserRole.RECEPTIONIST),
                "Wrong password rejected");
        assertThrows(ValidationException.class,
                () -> services.authService().authenticate("reception", "clinic123", UserRole.DOCTOR),
                "Cross-role login rejected");
        pass("Auth & RBAC verification");
    }

    private static Patient testPatientsFr1ToFr5(ServiceContainer services) {
        assertThrows(ValidationException.class,
                () -> services.patientService().registerPatient("A", LocalDate.of(1995, 1, 1), "Male", "123", "Lahore", ""),
                "FR5 invalid patient rejected");
        Patient p = services.patientService().registerPatient(
                "Bilal Ahmed", LocalDate.of(1992, 5, 10), "Male", "0300-7654321", "DHA Phase 6, Lahore", "0301-1112223");
        assertTrue(p.id().startsWith("P-"), "FR1 patient ID generated");
        assertTrue(services.patientService().searchPatients("Bilal").stream().anyMatch(x -> x.id().equals(p.id())), "FR2 search");
        services.patientService().updatePatient(p.id(), p.name(), p.dob(), p.gender(), "0300-7654322", "Updated Address", p.emergencyContact());
        assertTrue(services.patientService().findById(p.id()).orElseThrow().phone().equals("0300-7654322"), "FR3 update");
        pass("FR1-FR5 Patient CRUD & validation");
        return p;
    }

    private static Doctor testDoctorsFr6ToFr10(ServiceContainer services) {
        Doctor d = services.doctorService().registerDoctor("Dr. Kamran Siddiqui", "Cardiology", "Electrophysiologist", "MBBS, FCPS", 3000.0);
        assertTrue(d.id().startsWith("DOC-"), "FR6 doctor registered");
        services.doctorService().updateSchedule(d.id(), List.of("MONDAY", "WEDNESDAY"), List.of("11:00 AM", "11:30 AM"));
        services.doctorService().updateAvailability(d.id(), DoctorAvailability.AVAILABLE);
        assertTrue(services.doctorService().filterDoctors("Cardiology", "All Specializations").stream().anyMatch(x -> x.id().equals(d.id())), "FR10 filter");
        pass("FR6-FR10 Doctor registration, schedule, availability & filters");
        return d;
    }

    private static Appointment testAppointmentsFr11ToFr16(ServiceContainer services, Patient p, Doctor d) {
        LocalDate today = LocalDate.now();
        Appointment appt = services.appointmentService().bookAppointment(p.id(), d.id(), today, "11:00 AM", "Initial consult");
        assertTrue(appt.tokenNumber() >= 1 && appt.status() == AppointmentStatus.SCHEDULED, "FR11-FR12 appointment booked with token");

        // FR13: Double booking prevention
        assertThrows(ValidationException.class,
                () -> services.appointmentService().bookAppointment(p.id(), d.id(), today, "11:00 AM", "Duplicate slot"),
                "FR13 double-booking blocked");

        // Reschedule to 11:30 AM
        services.appointmentService().rescheduleAppointment(appt.apptId(), today, "11:30 AM");
        Appointment updated = services.appointmentService().findById(appt.apptId()).orElseThrow();
        assertTrue("11:30 AM".equals(updated.timeSlot()), "FR14 reschedule");

        // Iterator Pattern check
        AppointmentQueueIterator iter = services.appointmentService().getDoctorQueueIterator(d.id(), today, true);
        assertTrue(iter.hasNext() && iter.next().apptId().equals(appt.apptId()), "Iterator traverses scheduled queue");
        pass("FR11-FR16 Appointment booking, FR13 double-booking guard, reschedule & Iterator");
        return updated;
    }

    private static ClinicWorkflowFacade.FinalizationResult testConsultationFr17ToFr23(ServiceContainer services, Appointment appt) {
        // Clinician isolation check
        assertThrows(ValidationException.class,
                () -> services.consultationService().saveOrFinalizeConsultation(appt.apptId(), "DOC-999", "Fever", "Flu", "", List.of(), true),
                "Clinician isolation enforced");

        List<PrescriptionItem> rx = List.of(
                new PrescriptionItem("Panadol", "500mg", "1-0-1", "5 Days", "After meals"),
                new PrescriptionItem("Concor", "2.5mg", "1-0-0", "14 Days", "Morning")
        );

        ClinicWorkflowFacade.FinalizationResult result = services.workflowFacade().finalizeConsultationAndGenerateBill(
                appt.apptId(), appt.doctorId(), "Chest discomfort", "Mild Angina", "Advise ECG", rx);
        assertTrue(result.consultation().isLocked(), "FR23 consultation locked");
        assertTrue(result.consultation().prescriptionItems().size() == 2, "FR20-FR21 multi-medicine Rx persisted");

        // FR23: Immutability guard
        assertThrows(ValidationException.class,
                () -> services.consultationService().saveOrFinalizeConsultation(appt.apptId(), appt.doctorId(), "Edited", "Edited", "", rx, true),
                "FR23 post-finalization edit blocked");

        assertTrue(!services.consultationService().getPatientVisitHistory(appt.patientId()).isEmpty(), "FR22 stored in patient history");
        pass("FR17-FR23 Consultation, multi-medicine Rx, Facade & FR23 immutability");
        return result;
    }

    private static void testBillingFr24ToFr26(ServiceContainer services, Bill bill) {
        assertTrue(bill.status() == BillStatus.UNPAID, "FR24 unpaid bill auto-generated");
        assertTrue(Math.abs(bill.totalAmount() - (bill.doctorFee() + AppConfig.CLINIC_SERVICE_CHARGE)) < 0.01, "FR24 fee math");

        String note = services.billingService().recordPayment(bill.billId(), PaymentMethod.CASH, bill.totalAmount() + 200);
        assertTrue(note.contains("Change due"), "FR25 cash payment strategy note");

        Bill paid = services.billingService().findById(bill.billId()).orElseThrow();
        assertTrue(paid.status() == BillStatus.PAID, "FR25 bill marked PAID");

        ReceiptPrinterAdapter adapter = services.billingService().createReceiptAdapter(bill.billId());
        assertTrue(adapter.toReceiptText().contains("OFFICIAL PAYMENT RECEIPT"), "FR26 receipt formatted");
        pass("FR24-FR26 Billing math, payment settlement & ReceiptPrinterAdapter");
    }

    private static void testReportsFr27ToFr30(ServiceContainer services, Patient p) throws Exception {
        LocalDate today = LocalDate.now();
        assertTrue(!services.reportService().getAppointmentReport(today, today).isEmpty(), "FR27 appointment report");
        assertTrue(!services.reportService().getDoctorPerformanceReport(today, today).isEmpty(), "FR28 doctor report");
        assertTrue(!services.reportService().getPatientHistoryReport(p.id()).isEmpty(), "FR29 patient history report");
        List<Bill> rev = services.reportService().getRevenueReport(today, today);
        assertTrue(services.reportService().computeCollectedRevenue(rev) > 0, "FR30 revenue report");

        File csv = Files.createTempFile("report_", ".csv").toFile();
        csv.deleteOnExit();
        new CsvReportExportStrategy().export(csv, "Test Report", new String[]{"Col1"}, List.<String[]>of(new String[]{"Val1"}));
        assertTrue(csv.length() > 0, "CSV export strategy");
        pass("FR27-FR30 Executive & operational reports + CSV export");
    }

    private static void testPersistenceAcrossReconnect(String jdbcUrl, String patientId, String billId) {
        DatabaseManager reopened = DatabaseManager.createForUrl(jdbcUrl);
        ServiceContainer freshContainer = new ServiceContainer(reopened);
        assertTrue(freshContainer.patientService().findById(patientId).isPresent(), "Patient persisted across DB reconnect");
        Bill persistedBill = freshContainer.billingService().findById(billId).orElseThrow();
        assertTrue(persistedBill.status() == BillStatus.PAID, "Paid bill persisted across DB reconnect");
        pass("SQLite persistence verified across fresh reconnect");
    }

    private static void testSwingUiInstantiation(ServiceContainer services) throws Exception {
        ThemeManager.initialize();
        SwingUtilities.invokeAndWait(() -> {
            RoleSelectFrame roleFrame = new RoleSelectFrame(services);
            roleFrame.dispose();

            for (UserRole role : UserRole.values()) {
                LoginFrame loginFrame = new LoginFrame(services, role);
                loginFrame.dispose();
            }

            for (UserRole role : UserRole.values()) {
                User u = services.authService().getUsersByRole(role).get(0);
                MainApplicationFrame appFrame = new MainApplicationFrame(services, u);
                appFrame.dispose();
            }
        });
        pass("Swing EDT instantiation across all roles & frames");
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertThrows(Class<? extends Throwable> exType, Runnable action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (exType.isInstance(t)) return;
            throw new AssertionError("Expected " + exType.getSimpleName() + " for " + msg + " but got " + t);
        }
        throw new AssertionError("Expected exception for: " + msg);
    }

    private static void pass(String label) {
        passed++;
        System.out.println("[PASS] " + label);
    }
}
