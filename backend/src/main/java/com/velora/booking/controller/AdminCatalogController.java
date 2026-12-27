package com.velora.booking.controller;

import com.velora.booking.entity.ServiceItem;
import com.velora.booking.entity.StaffMember;
import com.velora.booking.repository.ServiceItemRepository;
import com.velora.booking.repository.StaffMemberRepository;
import com.velora.booking.service.AdminAuthService;
import com.velora.booking.service.DataSeeder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {

    private final AdminAuthService auth;
    private final ServiceItemRepository services;
    private final StaffMemberRepository staffMembers;
    private final DataSeeder seeder;

    public AdminCatalogController(
            AdminAuthService auth,
            ServiceItemRepository services,
            StaffMemberRepository staffMembers,
            DataSeeder seeder
    ) {
        this.auth = auth;
        this.services = services;
        this.staffMembers = staffMembers;
        this.seeder = seeder;
    }

    @GetMapping("/services")
    public List<PublicController.ServiceResponse> services(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        auth.requireAdmin(authorization);
        return services.findAll().stream().map(PublicController.ServiceResponse::from).toList();
    }

    @PostMapping("/services")
    public PublicController.ServiceResponse createService(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ServiceRequest request
    ) {
        auth.requireAdmin(authorization);
        ServiceItem service = applyService(new ServiceItem(), request);
        return PublicController.ServiceResponse.from(services.save(service));
    }

    @PutMapping("/services/{id}")
    public PublicController.ServiceResponse updateService(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequest request
    ) {
        auth.requireAdmin(authorization);
        ServiceItem service = services.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        return PublicController.ServiceResponse.from(services.save(applyService(service, request)));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<Void> deleteService(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id
    ) {
        auth.requireAdmin(authorization);
        ServiceItem service = services.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        service.setActive(false);
        services.save(service);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/staff")
    public List<PublicController.StaffResponse> staff(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        auth.requireAdmin(authorization);
        return staffMembers.findAll().stream().map(PublicController.StaffResponse::from).toList();
    }

    @PostMapping("/staff")
    public PublicController.StaffResponse createStaff(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody StaffRequest request
    ) {
        auth.requireAdmin(authorization);
        StaffMember member = applyStaff(new StaffMember(), request);
        member = staffMembers.save(member);
        seeder.createDefaultSchedules(member);
        return PublicController.StaffResponse.from(member);
    }

    @PutMapping("/staff/{id}")
    public PublicController.StaffResponse updateStaff(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id,
            @Valid @RequestBody StaffRequest request
    ) {
        auth.requireAdmin(authorization);
        StaffMember member = staffMembers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));
        return PublicController.StaffResponse.from(staffMembers.save(applyStaff(member, request)));
    }

    private ServiceItem applyService(ServiceItem service, ServiceRequest request) {
        service.setName(request.name().trim());
        service.setDescription(request.description() == null ? "" : request.description().trim());
        service.setDurationMinutes(request.durationMinutes());
        service.setPrice(request.price());
        service.setActive(request.active());
        return service;
    }

    private StaffMember applyStaff(StaffMember member, StaffRequest request) {
        member.setName(request.name().trim());
        member.setTitle(request.title().trim());
        member.setActive(request.active());
        return member;
    }

    public record ServiceRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @Min(15) @Max(480) int durationMinutes,
            @PositiveOrZero BigDecimal price,
            boolean active
    ) {
    }

    public record StaffRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 120) String title,
            boolean active
    ) {
    }
}
