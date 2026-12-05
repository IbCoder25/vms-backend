package com.vms.backend.modules.dashboard.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.modules.dashboard.dto.DashboardResponse;
import com.vms.backend.modules.dashboard.service.DashboardService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardResponse> getDashboard() {
        return ApiResponse.success(
                "Dashboard statistics retrieved successfully.",
                dashboardService.getDashboard()
        );
    }
}