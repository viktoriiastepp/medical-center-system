package com.medicalcenter.controller;

import com.medicalcenter.dto.DashboardResponse;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CurrentUserService currentUser;

    public DashboardController(DashboardService dashboardService, CurrentUserService currentUser) {
        this.dashboardService = dashboardService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public DashboardResponse dashboard() {
        return dashboardService.dashboard(currentUser.current());
    }
}
