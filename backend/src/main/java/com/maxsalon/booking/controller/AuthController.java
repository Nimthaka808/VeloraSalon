package com.maxsalon.booking.controller;

import com.maxsalon.booking.service.AdminAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/admin")
public class AuthController {
    private final AdminAuthService auth;
    public AuthController(AdminAuthService auth) { this.auth = auth; }
    @PostMapping("/login") public AdminAuthService.LoginResult login(@Valid @RequestBody LoginRequest request) { return auth.login(request.email(), request.password()); }
    @PostMapping("/logout") public ResponseEntity<Void> logout(@RequestHeader(value="Authorization", required=false) String authorization) { auth.logout(authorization); return ResponseEntity.noContent().build(); }
    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
}
