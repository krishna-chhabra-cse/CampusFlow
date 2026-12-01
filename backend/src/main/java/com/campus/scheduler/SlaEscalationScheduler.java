package com.campus.scheduler;

import com.campus.model.ApprovalTask;
import com.campus.model.Booking;
import com.campus.model.BookingStatus;
import com.campus.model.Role;
import com.campus.repository.ApprovalTaskRepository;
import com.campus.repository.BookingRepository;
import com.campus.service.AuditService;
import com.campus.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduled background daemon monitoring SLA compliance.
 * Implements:
 * - SLA Escalation to HOD
 * - Duplicate escalation prevention
 * - Comprehensive audit trail
 * Demonstrates Topic 10: Logging & Background Automated Workflows.
 */
@Component
public class SlaEscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlaEscalationScheduler.class);

    private final ApprovalTaskRepository approvalTaskRepository;
    private final BookingRepository bookingRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public SlaEscalationScheduler(ApprovalTaskRepository approvalTaskRepository,
                                  BookingRepository bookingRepository,
                                  AuditService auditService,
                                  NotificationService notificationService) {
        this.approvalTaskRepository = approvalTaskRepository;
        this.bookingRepository = bookingRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    /**
     * Checks for overdue approval requests every 30 seconds (configurable).
     */
    @Scheduled(fixedRateString = "${campus.sla.check-interval-ms:30000}")
    @Transactional
    public void scanAndEscalateBreachedSlaTasks() {
        LocalDateTime now = LocalDateTime.now();
        List<ApprovalTask> overdueTasks = approvalTaskRepository.findOverdueUnescalatedTasks(now);

        if (overdueTasks.isEmpty()) {
            return;
        }

        log.warn("SLA MONITOR: Found {} pending approval tasks that breached SLA deadline!", overdueTasks.size());

        for (ApprovalTask task : overdueTasks) {
            try {
                // Duplicate escalation prevention check
                if (task.isEscalated() || task.getStatus() != BookingStatus.PENDING) {
                    continue;
                }

                // New deadline for HOD review (24 hours extension)
                LocalDateTime newHodDeadline = now.plusHours(24);
                int updatedRows = approvalTaskRepository.escalateTask(task.getId(), Role.HOD, newHodDeadline);

                if (updatedRows > 0) {
                    // Update associated booking status to ESCALATED
                    bookingRepository.updateStatus(task.getBookingId(), BookingStatus.ESCALATED);

                    Booking booking = bookingRepository.findById(task.getBookingId()).orElse(null);
                    String bookingCode = booking != null ? booking.getBookingCode() : "N/A";

                    log.warn("SLA ESCALATION EXECUTED: Task ID={}, Booking Code={}, Original Assignee Role={}, New Assignee=HOD",
                            task.getId(), bookingCode, task.getAssignedRole());

                    // Audit Log (Topic 10 & 11)
                    auditService.recordAudit(
                            "SLA_BREACH_ESCALATED",
                            "BOOKING",
                            bookingCode,
                            null,
                            "SYSTEM_SLA_DAEMON",
                            String.format("Approval task #%d breached SLA deadline (%s). Escalated from %s to HOD.",
                                    task.getId(), task.getDeadline(), task.getAssignedRole())
                    );

                    // Notify Requester
                    if (booking != null) {
                        notificationService.notifyUser(booking.getUserId(),
                                "Booking Escalated to HOD",
                                "Your booking for " + task.getResourceName() +
                                " timed out with the initial approver and has been automatically escalated to the HOD for expedited action.");
                    }
                }
            } catch (Exception ex) {
                log.error("Error executing SLA escalation for Task ID={}: {}", task.getId(), ex.getMessage(), ex);
            }
        }
    }
}
