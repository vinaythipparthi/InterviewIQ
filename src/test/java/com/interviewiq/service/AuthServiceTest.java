package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.interviewiq.entity.User;
import com.interviewiq.repository.UserRepository;
import com.interviewiq.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthServiceTest {
  private final UserRepository users = mock(UserRepository.class);
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
  private final JwtService jwt =
      new JwtService("abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGH", 86_400_000);
  private final AuthService service = new AuthService(users, encoder, jwt);

  @Test
  void registrationPersistsHashAndReturnsToken() {
    when(users.findByEmail("user@example.com")).thenReturn(Optional.empty());
    when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    assertFalse(service.register("Candidate", "user@example.com", "verysecret").isBlank());
    var captor = org.mockito.ArgumentCaptor.forClass(User.class);
    verify(users).save(captor.capture());
    assertTrue(encoder.matches("verysecret", captor.getValue().getPassword()));
  }

  @Test
  void duplicateEmailIsRejected() {
    when(users.findByEmail("user@example.com")).thenReturn(Optional.of(new User()));
    assertThrows(
        IllegalArgumentException.class,
        () -> service.register("Candidate", "user@example.com", "verysecret"));
    verify(users, never()).save(any());
  }

  @Test
  void loginRejectsIncorrectPassword() {
    User user = new User();
    user.setEmail("user@example.com");
    user.setPassword(encoder.encode("correctpass"));
    when(users.findByEmail("user@example.com")).thenReturn(Optional.of(user));
    assertThrows(
        IllegalArgumentException.class, () -> service.login("user@example.com", "wrongpass"));
  }
}
