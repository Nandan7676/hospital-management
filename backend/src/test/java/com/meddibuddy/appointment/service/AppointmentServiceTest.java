package com.meddibuddy.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.meddibuddy.appointment.Appointment;
import com.meddibuddy.appointment.AppointmentRepository;
import com.meddibuddy.doctor.Doctor;
import com.meddibuddy.doctor.DoctorRepository;

class AppointmentServiceTest {
    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final AppointmentService service = new AppointmentService(repository, doctors);

    @Test
    void rejectsPastDates() {
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);
        assertThrows(ResponseStatusException.class,
                () -> service.book("patient@example.com", 1L,
                        LocalDate.now().minusDays(1), "09:00 AM", ""));
    }

    @Test
    void rejectsAlreadyBookedSlots() {
        LocalDate date = LocalDate.now().plusDays(1);
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);
        when(repository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                1L, date, "09:00 AM", "CANCELLED")).thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> service.book("patient@example.com", 1L, date, "09:00 AM", ""));
    }

    @Test
    void savesConfirmedAppointment() {
        LocalDate date = LocalDate.now().plusDays(1);
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);
        when(repository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = service.book(
                "patient@example.com", 1L, date, "09:00 AM", "Checkup");

        assertEquals("CONFIRMED", result.getStatus());
        assertEquals("09:00 AM", result.getAppointmentTime());
        verify(repository).save(any(Appointment.class));
        verify(doctors).findByIdForUpdate(1L);
    }

    @Test
    void rejectsCancellationOwnedByAnotherPatient() {
        Appointment appointment = new Appointment();
        appointment.setPatientEmail("owner@example.com");
        when(repository.findById(7L)).thenReturn(java.util.Optional.of(appointment));

        assertThrows(ResponseStatusException.class,
                () -> service.cancel(7L, "other@example.com"));
    }

    @Test
    void returnsBookedSlotsForSelectedDate() {
        LocalDate date = LocalDate.now().plusDays(2);
        Appointment morning = new Appointment();
        morning.setAppointmentTime("09:00 AM");
        Appointment afternoon = new Appointment();
        afternoon.setAppointmentTime("02:00 PM");
        when(repository.findByDoctorIdAndAppointmentDateAndStatusNot(
                1L, date, "CANCELLED")).thenReturn(java.util.List.of(afternoon, morning));

        assertEquals(java.util.List.of("02:00 PM", "09:00 AM"),
                service.findBookedSlots(1L, date));
    }

    @Test
    void rejectsReschedulingIntoAnOccupiedSlot() {
        LocalDate date = LocalDate.now().plusDays(2);
        Appointment appointment = new Appointment();
        appointment.setPatientEmail("patient@example.com");
        appointment.setDoctorId(1L);
        appointment.setStatus("CONFIRMED");
        when(repository.findById(7L)).thenReturn(java.util.Optional.of(appointment));
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);
        when(repository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                1L, date, "02:00 PM", "CANCELLED", 7L)).thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> service.reschedule(7L, "patient@example.com", date, "02:00 PM"));
    }

    @Test
    void reschedulesAnOwnedAppointment() {
        LocalDate date = LocalDate.now().plusDays(2);
        Appointment appointment = new Appointment();
        appointment.setPatientEmail("patient@example.com");
        appointment.setDoctorId(1L);
        appointment.setAppointmentDate(LocalDate.now().plusDays(1));
        appointment.setAppointmentTime("09:00 AM");
        appointment.setStatus("CONFIRMED");
        when(repository.findById(7L)).thenReturn(java.util.Optional.of(appointment));
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);
        when(repository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                1L, date, "02:00 PM", "CANCELLED", 7L)).thenReturn(false);
        when(repository.save(appointment)).thenReturn(appointment);

        Appointment result = service.reschedule(7L, "patient@example.com", date, "02:00 PM");

        assertEquals(date, result.getAppointmentDate());
        assertEquals("02:00 PM", result.getAppointmentTime());
    }

    @Test
    void rejectsUnsupportedAppointmentTimes() {
        doReturn(java.util.Optional.of(doctor())).when(doctors).findByIdForUpdate(1L);

        assertThrows(ResponseStatusException.class,
                () -> service.book("patient@example.com", 1L,
                        LocalDate.now().plusDays(1), "11:00 AM", ""));
    }

    private Doctor doctor() {
        Doctor doctor = mock(Doctor.class);
        when(doctor.getId()).thenReturn(1L);
        when(doctor.getName()).thenReturn("Dr. Test");
        when(doctor.getSpecialty()).thenReturn("General Physician");
        when(doctor.getFee()).thenReturn(500);
        return doctor;
    }
}
