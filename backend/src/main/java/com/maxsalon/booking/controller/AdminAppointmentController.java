package com.maxsalon.booking.controller;

import com.maxsalon.booking.entity.AppointmentStatus;
import com.maxsalon.booking.service.AdminAuthService;
import com.maxsalon.booking.service.AppointmentService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/appointments")
public class AdminAppointmentController {
    private final AdminAuthService auth; private final AppointmentService appointments;
    public AdminAppointmentController(AdminAuthService auth, AppointmentService appointments) { this.auth=auth; this.appointments=appointments; }
    @GetMapping public List<PublicController.AppointmentResponse> all(@RequestHeader(value="Authorization", required=false) String authorization) { auth.requireAdmin(authorization); return appointments.all().stream().map(PublicController.AppointmentResponse::from).toList(); }
    @PutMapping("/{id}/status") public PublicController.AppointmentResponse status(@RequestHeader(value="Authorization", required=false) String authorization, @PathVariable Long id, @RequestBody StatusRequest request) { auth.requireAdmin(authorization); return PublicController.AppointmentResponse.from(appointments.updateStatus(id, request.status())); }
    public record StatusRequest(AppointmentStatus status) {}
}
