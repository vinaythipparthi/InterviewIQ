package com.interviewiq.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtService jwt;
  private final UserDetailsService users;

  /** Stores JwtService and CustomUserDetailsService for token validation and user lookup. */
  public JwtAuthenticationFilter(JwtService jwt, UserDetailsService users) {
    this.jwt = jwt;
    this.users = users;
  }

  @Override
  /**
   * Reads a bearer token, extracts its email with JwtService, loads UserDetails, sets the security
   * context, and continues the filter chain.
   */
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String auth = request.getHeader("Authorization");
    if (auth != null
        && auth.startsWith("Bearer ")
        && SecurityContextHolder.getContext().getAuthentication() == null)
      try {
        var details = users.loadUserByUsername(jwt.subject(auth.substring(7)));
        var token =
            new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        token.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(token);
      } catch (RuntimeException ignored) {
        SecurityContextHolder.clearContext();
      }
    chain.doFilter(request, response);
  }
}
