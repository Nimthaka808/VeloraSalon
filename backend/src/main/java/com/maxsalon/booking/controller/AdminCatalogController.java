package com.maxsalon.booking.controller;

import com.maxsalon.booking.entity.ServiceItem;
import com.maxsalon.booking.entity.StaffMember;
import com.maxsalon.booking.repository.ServiceItemRepository;
import com.maxsalon.booking.repository.StaffMemberRepository;
import com.maxsalon.booking.service.AdminAuthService;
import com.maxsalon.booking.service.DataSeeder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {
    private final AdminAuthService auth; private final ServiceItemRepository services; private final StaffMemberRepository staff; private final DataSeeder seeder;
    public AdminCatalogController(AdminAuthService auth, ServiceItemRepository services, StaffMemberRepository staff, DataSeeder seeder) { this.auth=auth; this.services=services; this.staff=staff; this.seeder=seeder; }

    @GetMapping("/services") public List<PublicController.ServiceResponse> services(@RequestHeader(value="Authorization", required=false) String authorization) { auth.requireAdmin(authorization); return services.findAll().stream().map(PublicController.ServiceResponse::from).toList(); }
    @PostMapping("/services") public PublicController.ServiceResponse createService(@RequestHeader(value="Authorization", required=false) String authorization, @Valid @RequestBody ServiceRequest request) { auth.requireAdmin(authorization); ServiceItem s=apply(new ServiceItem(),request); return PublicController.ServiceResponse.from(services.save(s)); }
    @PutMapping("/services/{id}") public PublicController.ServiceResponse updateService(@RequestHeader(value="Authorization", required=false) String authorization,@PathVariable Long id,@Valid @RequestBody ServiceRequest request) { auth.requireAdmin(authorization); ServiceItem s=services.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Service not found")); return PublicController.ServiceResponse.from(services.save(apply(s,request))); }
    @DeleteMapping("/services/{id}") public ResponseEntity<Void> deleteService(@RequestHeader(value="Authorization", required=false) String authorization,@PathVariable Long id) { auth.requireAdmin(authorization); ServiceItem s=services.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Service not found")); s.setActive(false); services.save(s); return ResponseEntity.noContent().build(); }

    @GetMapping("/staff") public List<PublicController.StaffResponse> staff(@RequestHeader(value="Authorization", required=false) String authorization) { auth.requireAdmin(authorization); return staff.findAll().stream().map(PublicController.StaffResponse::from).toList(); }
    @PostMapping("/staff") public PublicController.StaffResponse createStaff(@RequestHeader(value="Authorization", required=false) String authorization,@Valid @RequestBody StaffRequest request) { auth.requireAdmin(authorization); StaffMember s=apply(new StaffMember(),request); s=staff.save(s); seeder.createDefaultSchedules(s); return PublicController.StaffResponse.from(s); }
    @PutMapping("/staff/{id}") public PublicController.StaffResponse updateStaff(@RequestHeader(value="Authorization", required=false) String authorization,@PathVariable Long id,@Valid @RequestBody StaffRequest request) { auth.requireAdmin(authorization); StaffMember s=staff.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Staff member not found")); return PublicController.StaffResponse.from(staff.save(apply(s,request))); }

    private ServiceItem apply(ServiceItem s, ServiceRequest r){ s.setName(r.name().trim()); s.setDescription(r.description()==null?"":r.description().trim()); s.setDurationMinutes(r.durationMinutes()); s.setPrice(r.price()); s.setActive(r.active()); return s; }
    private StaffMember apply(StaffMember s, StaffRequest r){ s.setName(r.name().trim()); s.setTitle(r.title().trim()); s.setActive(r.active()); return s; }
    public record ServiceRequest(@NotBlank @Size(max=120) String name,@Size(max=1000) String description,@Min(15) @Max(480) int durationMinutes,@PositiveOrZero BigDecimal price,boolean active) {}
    public record StaffRequest(@NotBlank @Size(max=120) String name,@NotBlank @Size(max=120) String title,boolean active) {}
}
