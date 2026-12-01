package com.campus.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a resource booking request.
 * Demonstrates Topic 3: Constructor Overloading.
 */
public class Booking {

    private Long id;
    private String bookingCode;
    private Long resourceId;
    private Long userId;
    private String purpose;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int attendeesCount;
    private BookingStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Additional transient helper fields for display
    private String resourceName;
    private String resourceType;
    private String userName;
    private String userEmail;

    // ==========================================
    // TOPIC 3: CONSTRUCTOR OVERLOADING
    // ==========================================

    // Overloaded Constructor 1: Default
    public Booking() {
        this.bookingCode = UUID.randomUUID().toString();
        this.status = BookingStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Overloaded Constructor 2: Minimal instant booking parameters
    public Booking(Long resourceId, Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        this();
        this.resourceId = resourceId;
        this.userId = userId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = "General Academic Usage";
        this.attendeesCount = 1;
    }

    // Overloaded Constructor 3: Standard user reservation request
    public Booking(Long resourceId, Long userId, String purpose,
                   LocalDateTime startTime, LocalDateTime endTime, int attendeesCount) {
        this(resourceId, userId, startTime, endTime);
        this.purpose = purpose;
        this.attendeesCount = attendeesCount;
    }

    // Overloaded Constructor 4: Full database/restoration constructor
    public Booking(Long id, String bookingCode, Long resourceId, Long userId, String purpose,
                   LocalDateTime startTime, LocalDateTime endTime, int attendeesCount,
                   BookingStatus status) {
        this.id = id;
        this.bookingCode = bookingCode;
        this.resourceId = resourceId;
        this.userId = userId;
        this.purpose = purpose;
        this.startTime = startTime;
        this.endTime = endTime;
        this.attendeesCount = attendeesCount;
        this.status = status;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBookingCode() { return bookingCode; }
    public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
    public Long getResourceId() { return resourceId; }
    public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public int getAttendeesCount() { return attendeesCount; }
    public void setAttendeesCount(int attendeesCount) { this.attendeesCount = attendeesCount; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
}
