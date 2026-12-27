package com.meddibuddy.appointment;

import java.time.Instant;
import java.time.LocalDate;

public record AppointmentResponse(
        Long id,
        String reference,
        String doctorName,
        String specialty,
        LocalDate appointmentDate,
        String appointmentTime,
        int fee,
        String status,
        String reason,
        Instant createdAt) {

    public static AppointmentResponse from(Appointment appointment) {
        String reference = "MB-" + Long.toString(appointment.getId(), 36)
                .toUpperCase(java.util.Locale.ROOT);
        return new AppointmentResponse(
                appointment.getId(),
                reference,
                appointment.getDoctorName(),
                appointment.getSpecialty(),
                appointment.getAppointmentDate(),
                appointment.getAppointmentTime(),
                appointment.getFee(),
                appointment.getStatus(),
                appointment.getReason(),
                appointment.getCreatedAt());
    }
}
