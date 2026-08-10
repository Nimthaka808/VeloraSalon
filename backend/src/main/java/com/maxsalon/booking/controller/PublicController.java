package com.maxsalon.booking.controller;

import com.maxsalon.booking.entity.Appointment;
import com.maxsalon.booking.entity.ServiceItem;
import com.maxsalon.booking.entity.StaffMember;
import com.maxsalon.booking.repository.ServiceItemRepository;
import com.maxsalon.booking.repository.StaffMemberRepository;
import com.maxsalon.booking.service.AppointmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final ServiceItemRepository services; private final StaffMemberRepository staff; private final AppointmentService appointments;
    public PublicController(ServiceItemRepository services, StaffMemberRepository staff, AppointmentService appointments) { this.services=services; this.staff=staff; this.appointments=appointments; }

    @GetMapping("/services") public List<ServiceResponse> services() { return services.findByActiveTrueOrderByNameAsc().stream().map(ServiceResponse::from).toList(); }
    @GetMapping("/staff") public List<StaffResponse> staff() { return staff.findByActiveTrueOrderByNameAsc().stream().map(StaffResponse::from).toList(); }
    @GetMapping("/availability") public List<AppointmentService.Slot> availability(@RequestParam Long serviceId, @RequestParam LocalDate date, @RequestParam(required=false) Long staffId) { return appointments.availability(serviceId, staffId, date); }
    @PostMapping("/appointments") public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request) { return AppointmentResponse.from(appointments.create(new AppointmentService.CreateRequest(request.serviceId(), request.staffId(), request.appointmentDate(), request.startTime(), request.customerName(), request.phone(), request.email(), request.notes()))); }
    @GetMapping("/appointments/lookup") public AppointmentResponse lookup(@RequestParam String reference, @RequestParam String phone) { return AppointmentResponse.from(appointments.lookup(reference, phone)); }

    public record CreateAppointmentRequest(@NotNull Long serviceId, @NotNull Long staffId, @NotNull LocalDate appointmentDate, @NotNull LocalTime startTime, @NotBlank @Size(max=120) String customerName, @NotBlank @Size(max=40) String phone, @Email @Size(max=160) String email, @Size(max=500) String notes) {}
    public record ServiceResponse(Long id, String name, String description, int durationMinutes, java.math.BigDecimal price, boolean active) { static ServiceResponse from(ServiceItem s){ return new ServiceResponse(s.getId(),s.getName(),s.getDescription(),s.getDurationMinutes(),s.getPrice(),s.isActive()); } }
    public record StaffResponse(Long id, String name, String title, boolean active) { static StaffResponse from(StaffMember s){ return new StaffResponse(s.getId(),s.getName(),s.getTitle(),s.isActive()); } }
    public record AppointmentResponse(Long id,String referenceCode,String customerName,String phone,String email,Long serviceId,String serviceName,java.math.BigDecimal servicePrice,int durationMinutes,Long staffId,String staffName,LocalDate appointmentDate,LocalTime startTime,LocalTime endTime,com.maxsalon.booking.entity.AppointmentStatus status,String notes,java.time.Instant createdAt) {
        public static AppointmentResponse from(Appointment a){ return new AppointmentResponse(a.getId(),a.getReferenceCode(),a.getCustomerName(),a.getPhone(),a.getEmail(),a.getService()==null?null:a.getService().getId(),a.getServiceName(),a.getServicePrice(),a.getDurationMinutes(),a.getStaff().getId(),a.getStaff().getName(),a.getAppointmentDate(),a.getStartTime(),a.getEndTime(),a.getStatus(),a.getNotes(),a.getCreatedAt()); }
    }
}
