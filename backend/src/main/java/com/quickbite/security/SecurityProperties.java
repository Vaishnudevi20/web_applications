package com.quickbite.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SecurityProperties {

    private final long expirationMinutes;

    public SecurityProperties(@Value("${app.security.jwt.expiration-minutes}") long expirationMinutes) {
        this.expirationMinutes = expirationMinutes;
    }

    public long expirationMinutes() { return expirationMinutes; }
}
