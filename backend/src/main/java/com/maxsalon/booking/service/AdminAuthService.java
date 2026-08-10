package com.maxsalon.booking.service;

import com.maxsalon.booking.entity.AdminSession;
import com.maxsalon.booking.entity.AdminUser;
import com.maxsalon.booking.repository.AdminSessionRepository;
import com.maxsalon.booking.repository.AdminUserRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class AdminAuthService {
    private final AdminUserRepository users;
    private final AdminSessionRepository sessions;
    private final PasswordService passwords;
    private final SecureRandom random = new SecureRandom();
    @Value("${app.session.hours}") private long sessionHours;

    public AdminAuthService(AdminUserRepository users, AdminSessionRepository sessions, PasswordService passwords) {
        this.users = users; this.sessions = sessions; this.passwords = passwords;
    }

    public LoginResult login(String email, String password) {
        AdminUser user = users.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwords.matches(password, user.getSalt(), user.getPasswordHash())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AdminSession session = new AdminSession(); session.setAdmin(user); session.setToken(token); session.setExpiresAt(Instant.now().plus(sessionHours, ChronoUnit.HOURS)); sessions.save(session);
        return new LoginResult(token, user.getName(), user.getEmail(), session.getExpiresAt());
    }

    public AdminUser requireAdmin(String authorization) {
        String token = extractToken(authorization);
        AdminSession session = sessions.findByToken(token).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session is invalid"));
        if (session.getExpiresAt().isBefore(Instant.now())) { sessions.delete(session); throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expired"); }
        return session.getAdmin();
    }

    @Transactional
    public void logout(String authorization) { sessions.deleteByToken(extractToken(authorization)); }

    private String extractToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing authentication token");
        return authorization.substring(7);
    }

    public record LoginResult(String token, String name, String email, Instant expiresAt) {}
}
