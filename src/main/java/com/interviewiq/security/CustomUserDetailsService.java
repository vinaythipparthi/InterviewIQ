package com.interviewiq.security;

import com.interviewiq.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {
  private final UserRepository users;

  /** Stores UserRepository for account lookup during authentication. */
  public CustomUserDetailsService(UserRepository users) {
    this.users = users;
  }

  @Override
  /**
   * Loads a user by email through UserRepository and adapts the account to Spring Security's
   * UserDetails.
   */
  public UserDetails loadUserByUsername(String email) {
    var user =
        users.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("User not found"));
    return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
        .password(user.getPassword())
        .roles(user.getRole())
        .build();
  }
}
