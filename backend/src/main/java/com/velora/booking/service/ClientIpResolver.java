package com.velora.booking.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Resolves the client IP for rate limiting.
 * X-Forwarded-For is only trusted when the app runs behind our own reverse proxy,
 * otherwise a client could spoof the header to bypass per-IP limits.
 */
@Component
public class ClientIpResolver {

    @Value("${app.trust-proxy:false}")
    private boolean trustProxy;

    public String resolve(HttpServletRequest request) {
        if (trustProxy) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
