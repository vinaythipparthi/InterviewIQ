package com.interviewiq.service;

import com.interviewiq.entity.User;
import com.interviewiq.repository.UserRepository;
import com.interviewiq.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtService jwt;

  /** Stores the account repository, password encoder, and JWT issuer. */
  public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
    this.users = users;
    this.encoder = encoder;
    this.jwt = jwt;
  }

  @Transactional
  /**
   * Normalizes and checks the email, hashes the password, saves the new user, and issues a JWT
   * through JwtService.generate.
   */
  public String register(String name, String email, String password) {
    String normalizedEmail = normalizeEmail(email);
    if (users.findByEmail(normalizedEmail).isPresent())
      throw new IllegalArgumentException("Email is already registered");
    User user = new User();
    user.setName(name);
    user.setEmail(normalizedEmail);
    user.setPassword(encoder.encode(password));
    users.save(user);
    return jwt.generate(user.getEmail());
  }

  /**
   * Loads the normalized email, verifies the password hash, and issues a JWT through
   * JwtService.generate.
   */
  public String login(String email, String password) {
    User user =
        users
            .findByEmail(normalizeEmail(email))
            .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
    if (!encoder.matches(password, user.getPassword()))
      throw new IllegalArgumentException("Invalid email or password");
    return jwt.generate(user.getEmail());
  }

  /** Uses the same email normalization for registration and login. */
  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(java.util.Locale.ROOT);
  }
}
