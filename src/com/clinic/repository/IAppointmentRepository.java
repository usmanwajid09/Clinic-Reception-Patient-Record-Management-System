package com.clinic.repository;

import com.clinic.model.Appointment;
import com.clinic.model.enums.AppointmentStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IAppointmentRepository {
    List<Appointment> findAll();
    Optional<Appointment> findById(String apptId);
    List<Appointment> findByDoctorAndDate(String doctorId, LocalDate date);
    List<Appointment> findByDateRange(LocalDate start, LocalDate end);
    boolean existsActiveSlot(String doctorId, LocalDate date, String timeSlot, String excludeApptId);
    int nextTokenForDoctorDate(String doctorId, LocalDate date);
    Appointment save(Appointment appointment);
    void updateSchedule(String apptId, LocalDate newDate, String newTimeSlot, int newToken);
    void updateStatus(String apptId, AppointmentStatus status);
    String nextId();
}
