package com.interviewiq.repository;

import com.interviewiq.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

  /** Finds the account associated with the supplied email address. */
  Optional<User> findByEmail(String email);
}
