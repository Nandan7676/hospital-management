package com.meddibuddy.doctor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.meddibuddy.doctor.Doctor;
import com.meddibuddy.doctor.DoctorRepository;
import com.meddibuddy.appointment.Appointment;
import com.meddibuddy.appointment.AppointmentRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:doctor-search;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import(DoctorService.class)
class DoctorServiceTest {
    @Autowired
    private DoctorRepository repository;

    @Autowired
    private DoctorService service;

    @Autowired
    private AppointmentRepository appointments;

    @BeforeEach
    void seedDirectory() {
        repository.deleteAll();
        repository.save(new Doctor(
                "Dr. Asha Rao", "Cardiologist", "12 years experience", 800,
                "New", 0, "Indiranagar, Bengaluru", "", "Heart care"));
        repository.save(new Doctor(
                "Dr. Nisha Das", "Pediatrician", "15 years experience", 700,
                "New", 0, "Jayanagar, Bengaluru", "", "Child care"));
        repository.save(new Doctor(
                "Dr. Ravi Kumar", "Dermatologist", "6 years experience", 500,
                "New", 0, "Pune", "", "Skin care"));
    }

    @Test
    void filtersByCityFeeAndMinimumExperienceThenSortsByFee() {
        var page = service.searchPage(
                null, null, "Bengaluru", 700, 900, 10, null,
                null, "fee_asc", 0, 9);

        assertEquals(2, page.totalElements());
        assertEquals("Dr. Nisha Das", page.items().get(0).name());
        assertEquals(15, page.items().get(0).experienceYears());
    }

    @Test
    void appliesDatabasePagination() {
        var page = service.searchPage(
                null, null, null, null, null, null, null, null,
                "name", 1, 1);

        assertEquals(3, page.totalElements());
        assertEquals(1, page.items().size());
        assertEquals(1, page.page());
        assertEquals(3, page.totalPages());
    }

    @Test
    void excludesDoctorsWithEveryAppointmentSlotBookedOnSelectedDate() {
        Long doctorId = repository.findAll().get(0).getId();
        LocalDate date = LocalDate.now().plusDays(2);
        List.of("09:00 AM", "10:30 AM", "12:00 PM", "02:00 PM", "03:30 PM", "05:00 PM")
                .forEach(time -> {
                    Appointment appointment = new Appointment();
                    appointment.setPatientEmail("patient@example.com");
                    appointment.setDoctorId(doctorId);
                    appointment.setDoctorName("Test doctor");
                    appointment.setSpecialty("Cardiologist");
                    appointment.setAppointmentDate(date);
                    appointment.setAppointmentTime(time);
                    appointment.setFee(800);
                    appointments.save(appointment);
                });

        var page = service.searchPage(
                null, null, null, null, null, null, null,
                date, "name", 0, 9);

        assertEquals(2, page.totalElements());
        org.junit.jupiter.api.Assertions.assertFalse(
                page.items().stream().anyMatch(item -> item.id().equals(doctorId)));
    }
}
