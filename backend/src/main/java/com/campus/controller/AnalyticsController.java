package com.campus.controller;

import com.campus.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('ADMIN', 'HOD', 'FACULTY', 'STUDENT')")
public class AnalyticsController {

    private final ReportService reportService;

    public AnalyticsController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public Map<String, Object> getAnalytics() {
        return reportService.getAnalyticsSummary();
    }
}
