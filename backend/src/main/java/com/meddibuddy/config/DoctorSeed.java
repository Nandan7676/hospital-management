package com.meddibuddy.config;
import com.meddibuddy.doctor.*;import org.springframework.boot.CommandLineRunner;import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;
@Configuration public class DoctorSeed {
 @Bean CommandLineRunner seedDoctors(DoctorRepository doctors){return args->{
   if(doctors.count()==0){
     doctors.save(new Doctor("Dr. Ananya Rao","Cardiologist","12 years experience",800,"New",0,"Indiranagar, Bengaluru","photo-1559839734-2b71ea197ec2","Patient-first heart health."));
     doctors.save(new Doctor("Dr. Rohan Mehta","Dermatologist","9 years experience",600,"New",0,"Koramangala, Bengaluru","photo-1612349317150-e413f6a5b16d","Personalized skin care."));
     doctors.save(new Doctor("Dr. Priya Nair","Pediatrician","15 years experience",700,"New",0,"Jayanagar, Bengaluru","photo-1594824476967-48c8b964273f","Comfortable visits for families."));
     doctors.save(new Doctor("Dr. Arjun Kapoor","Orthopedic","11 years experience",900,"New",0,"Whitefield, Bengaluru","photo-1622253692010-333f2da6031d","Modern orthopedic care."));
     return;
   }
   for(Doctor doctor:doctors.findAll()){
     if(doctor.getStoredExperienceYears()==null&&doctor.getExperienceYears()!=null){
       doctor.setExperienceYears(doctor.getExperienceYears());
       doctors.save(doctor);
     }
   }
 };}
}
