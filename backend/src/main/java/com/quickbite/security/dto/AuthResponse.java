package com.quickbite.security.dto;

public record AuthResponse(String token, String tokenType, long expiresInMinutes) { }
