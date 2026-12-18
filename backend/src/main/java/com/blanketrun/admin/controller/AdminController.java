package com.blanketrun.admin.controller;

import com.blanketrun.admin.dto.AdminOverviewResponse;
import com.blanketrun.admin.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminOverviewResponse getOverview() {
        return adminService.getOverview();
    }
}
