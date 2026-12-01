package com.campus.controller;

import com.campus.model.ApprovalTask;
import com.campus.security.SecurityUser;
import com.campus.service.ApprovalService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/approvals")
@PreAuthorize("hasAnyRole('ADMIN', 'HOD', 'FACULTY')")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    public record ApprovalDecisionRequest(
            boolean approve,
            String comments
    ) {}

    @GetMapping("/pending")
    public List<ApprovalTask> getPendingApprovals(@AuthenticationPrincipal SecurityUser authUser) {
        return approvalService.getPendingApprovals(authUser.getUser().getRole());
    }

    @PostMapping("/{taskId}/action")
    public ResponseEntity<?> processApproval(
            @PathVariable("taskId") Long taskId,
            @RequestBody ApprovalDecisionRequest request,
            @AuthenticationPrincipal SecurityUser authUser
    ) {
        approvalService.processApproval(
                taskId,
                request.approve(),
                request.comments(),
                authUser.getUser().getId(),
                authUser.getUser().getRole()
        );
        String status = request.approve() ? "APPROVED" : "REJECTED";
        return ResponseEntity.ok(Map.of("message", "Approval task processed successfully", "status", status));
    }
}
