package com.velora.booking.controller;

import com.velora.booking.service.AdminAuthService;
import com.velora.booking.service.ClientIpResolver;
import com.velora.booking.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/admin")
public class AuthController {

    private final AdminAuthService auth;
    private final RateLimiter rateLimiter;
    private final ClientIpResolver clientIpResolver;

    public AuthController(AdminAuthService auth, RateLimiter rateLimiter, ClientIpResolver clientIpResolver) {
        this.auth = auth;
        this.rateLimiter = rateLimiter;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping("/login")
    public AdminAuthService.LoginResult login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = clientIpResolver.resolve(httpRequest);
        rateLimiter.check(rateLimiter.key("admin-login-ip", clientIp), 10, 600);
        rateLimiter.check(rateLimiter.key("admin-login-email", request.email()), 5, 600);
        return auth.login(request.email(), request.password());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        auth.logout(authorization);
        return ResponseEntity.noContent().build();
    }

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {
    }
}
