package com.interviewiq.controller;

import com.interviewiq.entity.User;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
  private final UserRepository users;

  /** Stores UserRepository for reading and updating the signed-in user profile. */
  public UserController(UserRepository users) {
    this.users = users;
  }

  @GetMapping("/me")
  /** Loads the account matching the authenticated email and returns its public profile fields. */
  public Profile me(Authentication auth) {
    return profileOf(findUser(auth.getName()));
  }

  @PutMapping("/me")
  /**
   * Loads the authenticated account, updates its trimmed name, saves it through UserRepository, and
   * returns the updated profile.
   */
  public Profile update(Authentication auth, @Valid @RequestBody UpdateProfile input) {
    User user = findUser(auth.getName());
    user.setName(input.name().trim());
    users.save(user);
    return profileOf(user);
  }

  /** Loads the authenticated account through UserRepository. */
  private User findUser(String email) {
    return users
        .findByEmail(email)
        .orElseThrow(() -> new ResourceNotFoundException("User not found"));
  }

  /** Keeps password hashes and other private entity fields out of profile responses. */
  private Profile profileOf(User user) {
    return new Profile(user.getId(), user.getName(), user.getEmail(), user.getRole());
  }

  public record Profile(Long id, String name, String email, String role) {}

  public record UpdateProfile(@NotBlank @Size(max = 100) String name) {}
}
