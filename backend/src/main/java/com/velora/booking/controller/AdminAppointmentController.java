package com.velora.booking.controller;

import com.velora.booking.entity.AppointmentStatus;
import com.velora.booking.service.AdminAuthService;
import com.velora.booking.service.AppointmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/appointments")
public class AdminAppointmentController {

    private final AdminAuthService auth;
    private final AppointmentService appointments;

    public AdminAppointmentController(AdminAuthService auth, AppointmentService appointments) {
        this.auth = auth;
        this.appointments = appointments;
    }

    @GetMapping
    public List<PublicController.AppointmentResponse> all(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        auth.requireAdmin(authorization);
        return appointments.all().stream()
                .map(PublicController.AppointmentResponse::from)
                .toList();
    }

    @PutMapping("/{id}/status")
    public PublicController.AppointmentResponse status(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request
    ) {
        auth.requireAdmin(authorization);
        return PublicController.AppointmentResponse.from(appointments.updateStatus(id, request.status()));
    }

    public record StatusRequest(@NotNull AppointmentStatus status) {
    }
}
