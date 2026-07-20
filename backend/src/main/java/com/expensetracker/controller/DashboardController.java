package com.expensetracker.controller;

import com.expensetracker.dto.DashboardSummary;
import com.expensetracker.security.SecurityUtils;
import com.expensetracker.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public DashboardSummary summary(@RequestParam int year, @RequestParam int month) {
        return dashboardService.getSummary(SecurityUtils.currentUserId(), year, month);
    }
}
