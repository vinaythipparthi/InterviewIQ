package com.interviewiq.dto;

public record AuthResponse(boolean success, String token, String tokenType, String message) {}
