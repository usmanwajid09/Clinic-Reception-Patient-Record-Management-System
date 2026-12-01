package com.clinic.di;

import com.clinic.db.DataSeeder;
import com.clinic.db.DatabaseManager;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.patterns.StandardClinicFeeStrategy;
import com.clinic.repository.*;
import com.clinic.repository.sqlite.SqliteRepositoryFactory;
import com.clinic.service.*;
import com.clinic.validation.*;

/**
 * Central Dependency Injection Container (Dependency Inversion Principle).
 * Wires DatabaseManager -> RepositoryFactory -> Repositories -> Validators -> Services -> Facade.
 */
public final class ServiceContainer {
    private final DatabaseManager databaseManager;
    private final ClinicEventBus eventBus;

    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final ConsultationService consultationService;
    private final BillingService billingService;
    private final ReportService reportService;
    private final ClinicWorkflowFacade workflowFacade;

    public ServiceContainer(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
        DataSeeder.seedIfEmpty(databaseManager);

        this.eventBus = ClinicEventBus.getInstance();
        RepositoryFactory repoFactory = new SqliteRepositoryFactory(databaseManager);

        IUserRepository userRepo = repoFactory.createUserRepository();
        IPatientRepository patientRepo = repoFactory.createPatientRepository();
        IDoctorRepository doctorRepo = repoFactory.createDoctorRepository();
        IAppointmentRepository apptRepo = repoFactory.createAppointmentRepository();
        IConsultationRepository consRepo = repoFactory.createConsultationRepository();
        IBillRepository billRepo = repoFactory.createBillRepository();

        this.authService = new AuthService(userRepo);
        this.patientService = new PatientService(patientRepo, new PatientValidator(), eventBus);
        this.doctorService = new DoctorService(doctorRepo, new DoctorValidator(), eventBus);
        this.appointmentService = new AppointmentService(apptRepo, patientRepo, doctorRepo, new AppointmentValidator(), eventBus);
        this.consultationService = new ConsultationService(consRepo, apptRepo, new ConsultationValidator(), eventBus);
        this.billingService = new BillingService(billRepo, apptRepo, doctorRepo, new BillingValidator(), new StandardClinicFeeStrategy(), eventBus);
        this.reportService = new ReportService(apptRepo, doctorRepo, consRepo, billRepo);
        this.workflowFacade = new ClinicWorkflowFacade(consultationService, appointmentService, billingService);
    }

    public static ServiceContainer createDefault() {
        return new ServiceContainer(DatabaseManager.getInstance());
    }

    public DatabaseManager databaseManager() { return databaseManager; }
    public ClinicEventBus eventBus() { return eventBus; }
    public AuthService authService() { return authService; }
    public PatientService patientService() { return patientService; }
    public DoctorService doctorService() { return doctorService; }
    public AppointmentService appointmentService() { return appointmentService; }
    public ConsultationService consultationService() { return consultationService; }
    public BillingService billingService() { return billingService; }
    public ReportService reportService() { return reportService; }
    public ClinicWorkflowFacade workflowFacade() { return workflowFacade; }
}
