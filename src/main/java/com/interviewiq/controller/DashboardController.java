package com.interviewiq.controller;

import com.interviewiq.dto.DashboardResponse;
import com.interviewiq.service.DashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the authenticated user's dashboard summary. */
@RestController
public class DashboardController {
  private final DashboardService dashboardService;

  /** Stores DashboardService, which builds the dashboard data. */
  public DashboardController(DashboardService dashboardService) {
    this.dashboardService = dashboardService;
  }

  /** Uses the authenticated email to load scores, feedback metrics, and recent interviews. */
  @GetMapping("/api/dashboard")
  public DashboardResponse getDashboard(Authentication authentication) {
    return dashboardService.buildDashboard(authentication.getName());
  }
}
