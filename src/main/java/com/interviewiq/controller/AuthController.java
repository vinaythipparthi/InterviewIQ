package com.interviewiq.controller;

import com.interviewiq.dto.AuthDtos.LoginRequest;
import com.interviewiq.dto.AuthDtos.RegisterRequest;
import com.interviewiq.dto.AuthResponse;
import com.interviewiq.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/auth", "/auth"})
public class AuthController {
  private final AuthService auth;

  /** Stores AuthService for account registration and login. */
  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/register")
  /**
   * Validates the registration payload, delegates account creation and token issuance to
   * AuthService.register, and wraps the token in AuthResponse.
   */
  public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
    return new AuthResponse(
        true,
        auth.register(r.getName(), r.getEmail(), r.getPassword()),
        "Bearer",
        "Registration successful");
  }

  @PostMapping("/login")
  /**
   * Validates the login payload, delegates credential checking and token issuance to
   * AuthService.login, and wraps the token in AuthResponse.
   */
  public AuthResponse login(@Valid @RequestBody LoginRequest r) {
    return new AuthResponse(
        true, auth.login(r.getEmail(), r.getPassword()), "Bearer", "Login successful");
  }
}
