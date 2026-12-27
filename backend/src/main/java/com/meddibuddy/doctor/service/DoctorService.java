package com.meddibuddy.doctor.service;
import com.meddibuddy.doctor.*;import com.meddibuddy.appointment.AppointmentRepository;import org.springframework.data.domain.Page;import org.springframework.data.domain.PageRequest;import org.springframework.data.domain.Sort;import org.springframework.data.jpa.domain.Specification;import org.springframework.http.HttpStatus;import org.springframework.stereotype.Service;import org.springframework.web.server.ResponseStatusException;import jakarta.persistence.criteria.Predicate;import java.time.LocalDate;import java.util.ArrayList;import java.util.List;import java.util.Locale;
@Service public class DoctorService {
 public record DoctorRequest(String name,String specialty,String experience,int fee,String location,String image,String about){}
 private final DoctorRepository repo;private final AppointmentRepository appointments;public DoctorService(DoctorRepository repo,AppointmentRepository appointments){this.repo=repo;this.appointments=appointments;}
 public List<DoctorDto> search(String query,String specialty){return repo.findAll().stream().filter(d->specialty==null||specialty.isBlank()||d.getSpecialty().equalsIgnoreCase(specialty)).filter(d->query==null||query.isBlank()||(d.getName()+" "+d.getSpecialty()+" "+d.getLocation()).toLowerCase().contains(query.toLowerCase())).map(Doctor::toDto).toList();}
 public long specialtyCount(){return repo.findAll().stream().map(Doctor::getSpecialty).filter(s->s!=null&&!s.isBlank()).map(String::toLowerCase).distinct().count();}
 public DoctorSearchResponse searchPage(String query,String specialty,String city,Integer minFee,Integer maxFee,Integer minExperience,Integer maxExperience,LocalDate availableOn,String sort,int page,int size){
   if(page<0||size<1||size>50)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Page must be non-negative and size must be between 1 and 50");
   if(minFee!=null&&minFee<0||maxFee!=null&&maxFee<0||minExperience!=null&&minExperience<0||maxExperience!=null&&maxExperience<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Search filters must be zero or greater");
   if(minFee!=null&&maxFee!=null&&minFee>maxFee||minExperience!=null&&maxExperience!=null&&minExperience>maxExperience)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Minimum filters must not exceed maximum filters");
   String normalizedQuery=clean(query),normalizedSpecialty=clean(specialty),normalizedCity=clean(city);
   List<Long> fullyBookedDoctorIds=availableOn==null?List.of():appointments.findFullyBookedDoctorIds(availableOn,"CANCELLED");
   Specification<Doctor> criteria=(root,queryBuilder,cb)->{
     List<Predicate> predicates=new ArrayList<>();
     if(normalizedQuery!=null){String pattern="%"+normalizedQuery.toLowerCase(Locale.ROOT)+"%";predicates.add(cb.or(cb.like(cb.lower(root.get("name")),pattern),cb.like(cb.lower(root.get("specialty")),pattern),cb.like(cb.lower(root.get("location")),pattern)));}
     if(normalizedSpecialty!=null)predicates.add(cb.equal(cb.lower(root.get("specialty")),normalizedSpecialty.toLowerCase(Locale.ROOT)));
     if(normalizedCity!=null)predicates.add(cb.like(cb.lower(root.get("location")),"%"+normalizedCity.toLowerCase(Locale.ROOT)+"%"));
     if(minFee!=null)predicates.add(cb.greaterThanOrEqualTo(root.get("fee"),minFee));
     if(maxFee!=null)predicates.add(cb.lessThanOrEqualTo(root.get("fee"),maxFee));
     if(minExperience!=null)predicates.add(cb.greaterThanOrEqualTo(root.get("experienceYears"),minExperience));
     if(maxExperience!=null)predicates.add(cb.lessThanOrEqualTo(root.get("experienceYears"),maxExperience));
     if(!fullyBookedDoctorIds.isEmpty())predicates.add(cb.not(root.get("id").in(fullyBookedDoctorIds)));
     return cb.and(predicates.toArray(Predicate[]::new));
   };
   String sortMode=sort==null||sort.isBlank()?"name":sort;
   Sort ordering=switch(sortMode){case "name"->Sort.by("name").ascending();case "fee_asc"->Sort.by("fee").ascending().and(Sort.by("name").ascending());case "fee_desc"->Sort.by("fee").descending().and(Sort.by("name").ascending());case "experience_desc"->Sort.by("experienceYears").descending().and(Sort.by("name").ascending());default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported doctor sort order");};
   Page<Doctor> result=repo.findAll(criteria,PageRequest.of(page,size,ordering));
   return new DoctorSearchResponse(result.getContent().stream().map(Doctor::toDto).toList(),result.getNumber(),result.getSize(),result.getTotalElements(),result.getTotalPages());
 }
 public DoctorDto get(Long id){return repo.findById(id).map(Doctor::toDto).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Doctor not found"));}
 public DoctorDto create(DoctorRequest r){if(r.name()==null||r.name().isBlank()||r.specialty()==null||r.specialty().isBlank()||r.fee()<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Name, specialty and a valid fee are required");Doctor d=new Doctor(r.name().trim(),r.specialty().trim(),safe(r.experience(),"Experienced specialist"),r.fee(),"New",0,safe(r.location(),"Location not provided"),safe(r.image(),"photo-1559839734-2b71ea197ec2"),safe(r.about(),"Dedicated to providing thoughtful, patient-first care."));return repo.save(d).toDto();}
 public DoctorDto update(Long id,DoctorRequest r){Doctor d=repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Doctor not found"));if(r.name()==null||r.name().isBlank()||r.specialty()==null||r.specialty().isBlank()||r.fee()<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Name, specialty and a valid fee are required");d.setName(r.name().trim());d.setSpecialty(r.specialty().trim());d.setExperience(safe(r.experience(),d.getExperience()));d.setFee(r.fee());d.setLocation(safe(r.location(),d.getLocation()));d.setImage(safe(r.image(),d.getImage()));d.setAbout(safe(r.about(),d.getAbout()));return repo.save(d).toDto();}
 public void delete(Long id){if(!repo.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Doctor not found");repo.deleteById(id);}public long count(){return repo.count();}
 private String safe(String v,String fallback){return v==null||v.isBlank()?fallback:v.trim();}
 private String clean(String value){return value==null||value.isBlank()?null:value.trim();}
}
