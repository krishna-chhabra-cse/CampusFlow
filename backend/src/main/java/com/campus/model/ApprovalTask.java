package com.campus.model;

import java.time.LocalDateTime;

public class ApprovalTask {

    private Long id;
    private Long bookingId;
    private Role assignedRole;
    private Long assignedUserId;
    private Long actionByUserId;
    private BookingStatus status;
    private LocalDateTime deadline;
    private boolean escalated;
    private LocalDateTime escalatedAt;
    private String comments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Transient fields for dashboard display
    private String resourceName;
    private String requesterName;
    private String purpose;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public ApprovalTask() {
        this.status = BookingStatus.PENDING;
        this.escalated = false;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public ApprovalTask(Long bookingId, Role assignedRole, LocalDateTime deadline) {
        this();
        this.bookingId = bookingId;
        this.assignedRole = assignedRole;
        this.deadline = deadline;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public Role getAssignedRole() { return assignedRole; }
    public void setAssignedRole(Role assignedRole) { this.assignedRole = assignedRole; }
    public Long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(Long assignedUserId) { this.assignedUserId = assignedUserId; }
    public Long getActionByUserId() { return actionByUserId; }
    public void setActionByUserId(Long actionByUserId) { this.actionByUserId = actionByUserId; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public boolean isEscalated() { return escalated; }
    public void setEscalated(boolean escalated) { this.escalated = escalated; }
    public LocalDateTime getEscalatedAt() { return escalatedAt; }
    public void setEscalatedAt(LocalDateTime escalatedAt) { this.escalatedAt = escalatedAt; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
}
