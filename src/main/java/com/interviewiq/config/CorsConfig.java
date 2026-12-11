package com.interviewiq.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
  private final String allowedOrigin;

  /** Stores the configured frontend origin used by the CORS rules. */
  public CorsConfig(@Value("${APP_CORS_ORIGIN:http://localhost:3000}") String allowedOrigin) {
    this.allowedOrigin = allowedOrigin;
  }

  @Override
  /** Registers allowed origins, HTTP methods, and headers for API routes. */
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/api/**")
        .allowedOriginPatterns(allowedOrigin)
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("Authorization", "Content-Type");
  }
}
