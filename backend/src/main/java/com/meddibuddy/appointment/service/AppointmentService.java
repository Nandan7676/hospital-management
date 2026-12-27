package com.meddibuddy.appointment.service;
import com.meddibuddy.appointment.*;import com.meddibuddy.doctor.Doctor;import com.meddibuddy.doctor.DoctorRepository;import org.springframework.http.HttpStatus;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.server.ResponseStatusException;import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;import java.util.List;
@Service
public class AppointmentService {
    private static final DateTimeFormatter TWELVE_HOUR =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final AppointmentRepository repo;
    private final DoctorRepository doctors;

    public AppointmentService(AppointmentRepository repo, DoctorRepository doctors) {
        this.repo = repo;
        this.doctors = doctors;
    }

    @Transactional
    public Appointment book(String email, Long doctorId, LocalDate date, String time, String reason) {
        if (date == null || doctorId == null || time == null || time.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doctor, date and time are required");
        }
        Doctor d = doctors.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        String normalizedTime = normalizeSlot(time);
        validateFutureSlot(date, normalizedTime);
        if (repo.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                d.getId(), date, normalizedTime, "CANCELLED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That time is already booked");
        }

        Appointment a = new Appointment();
        a.setPatientEmail(email);
        a.setDoctorId(d.getId());
        a.setDoctorName(d.getName());
        a.setSpecialty(d.getSpecialty());
        a.setAppointmentDate(date);
        a.setAppointmentTime(normalizedTime);
        a.setFee(d.getFee());
        a.setReason(reason);
        return repo.save(a);
    }

    public long count() {
        return repo.count();
    }

    public List<Appointment> findMine(String email) {
        return repo.findByPatientEmailOrderByAppointmentDateDesc(email);
    }

    public List<String> findBookedSlots(Long doctorId, LocalDate date) {
        if (doctorId == null || date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doctor and date are required");
        }
        if (date.isBefore(LocalDate.now())) {
            return List.of();
        }
        return repo.findByDoctorIdAndAppointmentDateAndStatusNot(doctorId, date, "CANCELLED")
                .stream()
                .map(Appointment::getAppointmentTime)
                .sorted()
                .distinct()
                .toList();
    }

    @Transactional
    public Appointment reschedule(Long id, String email, LocalDate date, String time) {
        Appointment appointment = repo.findById(id)
                .filter(item -> item.getPatientEmail().equalsIgnoreCase(email))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Appointment not found"));
        if (!List.of("PENDING", "CONFIRMED").contains(appointment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Appointment can no longer be rescheduled");
        }
        if (date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment date is required");
        }

        Doctor doctor = doctors.findByIdForUpdate(appointment.getDoctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        String normalizedTime = normalizeSlot(time);
        validateFutureSlot(date, normalizedTime);
        boolean occupied = repo.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                doctor.getId(), date, normalizedTime, "CANCELLED", id);
        if (occupied) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That time is already booked");
        }

        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(normalizedTime);
        return repo.save(appointment);
    }

    @Transactional
    public Appointment cancel(Long id, String email) {
        Appointment a = repo.findById(id)
                .filter(x -> x.getPatientEmail().equalsIgnoreCase(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (!List.of("PENDING", "CONFIRMED").contains(a.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Appointment can no longer be cancelled");
        }
        a.setStatus("CANCELLED");
        return repo.save(a);
    }

    private String normalizeSlot(String time) {
        String normalized = time == null ? "" : time.trim().toUpperCase(Locale.ENGLISH);
        try {
            LocalTime.parse(normalized, TWELVE_HOUR);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid appointment time");
        }
        if (!List.of("09:00 AM", "10:30 AM", "12:00 PM", "02:00 PM", "03:30 PM", "05:00 PM")
                .contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an available appointment time");
        }
        return normalized;
    }

    private void validateFutureSlot(LocalDate date, String time) {
        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment date must not be in the past");
        }
        LocalTime appointmentTime = LocalTime.parse(time, TWELVE_HOUR);
        if (date.isEqual(LocalDate.now()) && !appointmentTime.isAfter(LocalTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a future appointment time");
        }
    }
}

