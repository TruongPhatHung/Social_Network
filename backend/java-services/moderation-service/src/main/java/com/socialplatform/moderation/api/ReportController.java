package com.socialplatform.moderation.api;

import com.socialplatform.moderation.api.dto.CreateReportRequest;
import com.socialplatform.moderation.api.dto.PagedResponse;
import com.socialplatform.moderation.api.dto.ReportResponse;
import com.socialplatform.moderation.application.ReportService;
import com.socialplatform.moderation.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> createReport(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.submitReport(user, request));
    }

    @GetMapping("/me")
    public ResponseEntity<PagedResponse<ReportResponse>> getMyReports(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reportService.getMyReports(user, page, size));
    }
}
