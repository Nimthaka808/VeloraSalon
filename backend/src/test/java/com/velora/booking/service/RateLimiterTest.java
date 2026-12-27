package com.velora.booking.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    @Test
    void allowsRequestsUpToLimitThenRejectsWithTooManyRequests() {
        RateLimiter limiter = new RateLimiter();
        String key = limiter.key("login", "user@example.com");

        for (int i = 0; i < 3; i++) {
            assertThatCode(() -> limiter.check(key, 3, 60)).doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> limiter.check(key, 3, 60))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void keysAreIsolatedByActionAndIdentifier() {
        RateLimiter limiter = new RateLimiter();

        assertThat(limiter.key("login", "  USER@Example.com "))
                .isEqualTo("login:user@example.com");
        assertThat(limiter.key("login", "a@example.com"))
                .isNotEqualTo(limiter.key("login", "b@example.com"));
        assertThat(limiter.key("login", "a@example.com"))
                .isNotEqualTo(limiter.key("booking", "a@example.com"));
    }
}
