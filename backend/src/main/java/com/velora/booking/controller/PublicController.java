package com.velora.booking.controller;

import com.velora.booking.entity.Appointment;
import com.velora.booking.entity.ServiceItem;
import com.velora.booking.entity.StaffMember;
import com.velora.booking.repository.ServiceItemRepository;
import com.velora.booking.repository.StaffMemberRepository;
import com.velora.booking.service.AppointmentService;
import com.velora.booking.service.ClientIpResolver;
import com.velora.booking.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final ServiceItemRepository services;
    private final StaffMemberRepository staffMembers;
    private final AppointmentService appointments;
    private final RateLimiter rateLimiter;
    private final ClientIpResolver clientIpResolver;

    public PublicController(
            ServiceItemRepository services,
            StaffMemberRepository staffMembers,
            AppointmentService appointments,
            RateLimiter rateLimiter,
            ClientIpResolver clientIpResolver
    ) {
        this.services = services;
        this.staffMembers = staffMembers;
        this.appointments = appointments;
        this.rateLimiter = rateLimiter;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping("/services")
    public List<ServiceResponse> services() {
        return services.findByActiveTrueOrderByNameAsc().stream()
                .map(ServiceResponse::from)
                .toList();
    }

    @GetMapping("/staff")
    public List<StaffResponse> staff() {
        return staffMembers.findByActiveTrueOrderByNameAsc().stream()
                .map(StaffResponse::from)
                .toList();
    }

    @GetMapping("/availability")
    public List<AppointmentService.Slot> availability(
            @RequestParam Long serviceId,
            @RequestParam LocalDate date,
            @RequestParam(required = false) Long staffId
    ) {
        return appointments.availability(serviceId, staffId, date);
    }

    @PostMapping("/appointments")
    public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request, HttpServletRequest httpRequest) {
        rateLimiter.check(rateLimiter.key("booking-create", clientIpResolver.resolve(httpRequest)), 10, 600);
        Appointment appointment = appointments.create(new AppointmentService.CreateRequest(
                request.serviceId(),
                request.staffId(),
                request.appointmentDate(),
                request.startTime(),
                request.customerName(),
                request.email(),
                request.notes()
        ));
        return AppointmentResponse.from(appointment);
    }

    @GetMapping("/appointments/lookup")
    public AppointmentResponse lookup(@RequestParam String reference, @RequestParam String email, HttpServletRequest httpRequest) {
        rateLimiter.check(rateLimiter.key("booking-lookup", clientIpResolver.resolve(httpRequest)), 30, 600);
        return AppointmentResponse.from(appointments.lookup(reference, email));
    }

    @PostMapping("/appointments/cancel")
    public AppointmentResponse cancel(@Valid @RequestBody LookupRequest request, HttpServletRequest httpRequest) {
        rateLimiter.check(rateLimiter.key("booking-cancel", clientIpResolver.resolve(httpRequest)), 10, 600);
        return AppointmentResponse.from(appointments.cancelByCustomer(request.reference(), request.email()));
    }

    public record CreateAppointmentRequest(
            @NotNull Long serviceId,
            @NotNull Long staffId,
            @NotNull LocalDate appointmentDate,
            @NotNull LocalTime startTime,
            @NotBlank @Size(max = 120) String customerName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 500) String notes
    ) {
    }

    public record LookupRequest(
            @NotBlank @Size(max = 20) String reference,
            @NotBlank @Email @Size(max = 160) String email
    ) {
    }

    public record ServiceResponse(
            Long id,
            String name,
            String description,
            int durationMinutes,
            BigDecimal price,
            boolean active
    ) {
        static ServiceResponse from(ServiceItem service) {
            return new ServiceResponse(
                    service.getId(),
                    service.getName(),
                    service.getDescription(),
                    service.getDurationMinutes(),
                    service.getPrice(),
                    service.isActive()
            );
        }
    }

    public record StaffResponse(Long id, String name, String title, boolean active) {
        static StaffResponse from(StaffMember member) {
            return new StaffResponse(member.getId(), member.getName(), member.getTitle(), member.isActive());
        }
    }

    public record AppointmentResponse(
            Long id,
            String referenceCode,
            String customerName,
            String email,
            Long serviceId,
            String serviceName,
            BigDecimal servicePrice,
            int durationMinutes,
            Long staffId,
            String staffName,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            com.velora.booking.entity.AppointmentStatus status,
            String notes,
            Instant createdAt
    ) {
        public static AppointmentResponse from(Appointment appointment) {
            return new AppointmentResponse(
                    appointment.getId(),
                    appointment.getReferenceCode(),
                    appointment.getCustomerName(),
                    appointment.getEmail(),
                    appointment.getService() == null ? null : appointment.getService().getId(),
                    appointment.getServiceName(),
                    appointment.getServicePrice(),
                    appointment.getDurationMinutes(),
                    appointment.getStaff().getId(),
                    appointment.getStaff().getName(),
                    appointment.getAppointmentDate(),
                    appointment.getStartTime(),
                    appointment.getEndTime(),
                    appointment.getStatus(),
                    appointment.getNotes(),
                    appointment.getCreatedAt()
            );
        }
    }
}
