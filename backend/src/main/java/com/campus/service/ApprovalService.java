package com.campus.service;

import com.campus.exception.ResourceNotFoundException;
import com.campus.exception.UnauthorizedApprovalException;
import com.campus.model.*;
import com.campus.repository.ApprovalTaskRepository;
import com.campus.repository.BookingRepository;
import com.campus.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service managing multi-tier approval workflows and SLA tracking.
 * Demonstrates Topic 6: Exception Handling, Topic 10: Logging, Topic 11: Transactional Consistency.
 */
@Service
public class ApprovalService {

    private static final Logger log = LoggerFactory.getLogger(ApprovalService.class);

    private final ApprovalTaskRepository approvalTaskRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ApprovalService(ApprovalTaskRepository approvalTaskRepository,
                           BookingRepository bookingRepository,
                           UserRepository userRepository,
                           AuditService auditService,
                           NotificationService notificationService) {
        this.approvalTaskRepository = approvalTaskRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    public List<ApprovalTask> getPendingApprovals(Role userRole) {
        if (userRole == Role.ADMIN) {
            return approvalTaskRepository.findAllPending();
        } else if (userRole == Role.HOD) {
            // HOD can see HOD assigned tasks as well as escalated tasks
            List<ApprovalTask> hodTasks = approvalTaskRepository.findPendingByRole(Role.HOD);
            return hodTasks;
        } else if (userRole == Role.FACULTY) {
            return approvalTaskRepository.findPendingByRole(Role.FACULTY);
        } else {
            return List.of(); // Students cannot approve
        }
    }

    @Transactional
    public void processApproval(Long taskId, boolean approve, String comments, Long approverUserId, Role approverRole) {
        log.info("Processing approval decision: Task ID={}, Decision={}, Approver Role={}",
                taskId, approve ? "APPROVE" : "REJECT", approverRole);

        if (approverRole == Role.STUDENT) {
            throw new UnauthorizedApprovalException("Students are not authorized to approve resource requests.");
        }

        ApprovalTask task = approvalTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval task not found with ID: " + taskId));

        if (task.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException("Task has already been processed with status: " + task.getStatus());
        }

        // Validate approver hierarchy
        if (approverRole == Role.FACULTY && task.getAssignedRole() != Role.FACULTY) {
            throw new UnauthorizedApprovalException("Faculty cannot approve tasks assigned to role: " + task.getAssignedRole());
        }

        User approver = userRepository.findById(approverUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Approver user not found: " + approverUserId));

        Booking booking = bookingRepository.findById(task.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Associated booking not found: " + task.getBookingId()));

        BookingStatus newStatus = approve ? BookingStatus.CONFIRMED : BookingStatus.REJECTED;

        // Update Task and Booking
        approvalTaskRepository.updateStatusAndComment(taskId, newStatus, comments, approverUserId);
        bookingRepository.updateStatus(booking.getId(), newStatus);

        String actionName = approve ? "APPROVE_BOOKING" : "REJECT_BOOKING";
        auditService.recordAudit(actionName, "BOOKING", booking.getBookingCode(),
                approverUserId, approver.getUsername(),
                String.format("Action by %s (%s). Comments: %s", approver.getFullName(), approverRole, comments));

        log.info("Approval task ID={} marked as {} by {}", taskId, newStatus, approver.getUsername());

        // Notify Requester
        String msgTitle = approve ? "Booking Approved & Confirmed!" : "Booking Request Declined";
        String msgContent = String.format("Your booking request for %s has been %s by %s. Comments: %s",
                task.getResourceName() != null ? task.getResourceName() : "Resource",
                approve ? "APPROVED" : "REJECTED",
                approver.getFullName(),
                (comments != null && !comments.isBlank()) ? comments : "None");
        notificationService.notifyUser(booking.getUserId(), msgTitle, msgContent);
    }
}
