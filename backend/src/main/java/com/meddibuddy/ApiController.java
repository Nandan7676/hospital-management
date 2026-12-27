package com.meddibuddy;
import com.meddibuddy.appointment.*;import com.meddibuddy.appointment.service.AppointmentService;import com.meddibuddy.doctor.*;import com.meddibuddy.doctor.service.DoctorService;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import org.springframework.security.core.Authentication;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.time.*;import java.util.*;
@RestController @RequestMapping("/api")
public class ApiController {
 private final AppointmentService appointments;private final DoctorService doctors;public ApiController(AppointmentService appointments,DoctorService doctors){this.appointments=appointments;this.doctors=doctors;}
 @GetMapping("/doctors") public List<DoctorDto> doctors(@RequestParam(required=false) String search,@RequestParam(required=false) String specialty){return doctors.search(search,specialty);}
 @GetMapping("/doctors/search") public DoctorSearchResponse searchDoctors(@RequestParam(required=false) String q,@RequestParam(required=false) String specialty,@RequestParam(required=false) String city,@RequestParam(required=false) Integer minFee,@RequestParam(required=false) Integer maxFee,@RequestParam(required=false) Integer minExperience,@RequestParam(required=false) Integer maxExperience,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate availableOn,@RequestParam(defaultValue="name") String sort,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="9") int size){return doctors.searchPage(q,specialty,city,minFee,maxFee,minExperience,maxExperience,availableOn,sort,page,size);}
 @GetMapping("/doctors/{id}") public DoctorDto doctor(@PathVariable Long id){return doctors.get(id);}
 @GetMapping("/doctors/{id}/availability") public Map<String,Object> availability(@PathVariable Long id,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date){return Map.of("doctorId",id,"date",date.toString(),"bookedSlots",appointments.findBookedSlots(id,date));}
 public record Booking(@NotNull Long doctorId,@NotNull LocalDate date,@NotBlank String time,String reason){}
 @PostMapping("/appointments") public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody Booking b,Authentication auth){return ResponseEntity.status(201).body(AppointmentResponse.from(appointments.book(auth.getName(),b.doctorId(),b.date(),b.time(),b.reason())));}
 @GetMapping("/appointments/my") public List<AppointmentResponse> my(Authentication auth){return appointments.findMine(auth.getName()).stream().map(AppointmentResponse::from).toList();}
 public record Reschedule(@NotNull LocalDate date,@NotBlank String time){}
 @PatchMapping("/appointments/{id}/reschedule") public AppointmentResponse reschedule(@PathVariable Long id,@Valid @RequestBody Reschedule request,Authentication auth){return AppointmentResponse.from(appointments.reschedule(id,auth.getName(),request.date(),request.time()));}
 @PatchMapping("/appointments/{id}/cancel") public AppointmentResponse cancel(@PathVariable Long id,Authentication auth){return AppointmentResponse.from(appointments.cancel(id,auth.getName()));}
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","ok","application","MeddiBuddy");}
 @GetMapping("/public/stats") public Map<String,Long> publicStats(){return Map.of("doctorCount",doctors.count(),"specialtyCount",doctors.specialtyCount());}
 @GetMapping("/admin/dashboard") public Map<String,Object> admin(){return Map.of("doctorCount",doctors.count(),"appointmentCount",appointments.count());}
}
