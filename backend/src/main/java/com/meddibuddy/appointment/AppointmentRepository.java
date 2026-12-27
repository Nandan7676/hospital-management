package com.meddibuddy.appointment;
import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface AppointmentRepository extends JpaRepository<Appointment,Long>{
    List<Appointment> findByPatientEmailOrderByAppointmentDateDesc(String email);
    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
            Long doctorId, java.time.LocalDate date, String time, String status);
    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
            Long doctorId, java.time.LocalDate date, String time, String status, Long id);
    List<Appointment> findByDoctorIdAndAppointmentDateAndStatusNot(
            Long doctorId, java.time.LocalDate date, String status);
    @Query("select a.doctorId from Appointment a where a.appointmentDate = :date and a.status <> :status group by a.doctorId having count(distinct a.appointmentTime) >= 6")
    List<Long> findFullyBookedDoctorIds(@Param("date") java.time.LocalDate date, @Param("status") String status);
}
