package com.campus.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serializable snapshot entity for audit, backup, and historical reporting.
 * Demonstrates Topic 9: Object Serialization and Deserialization.
 */
public class BookingReportSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1001L;

    private String snapshotId;
    private String generatedBy;
    private LocalDateTime generatedAt;
    private int totalBookingsCount;
    private int confirmedCount;
    private int pendingCount;
    private int escalatedCount;
    private int rejectedCount;

    // Resource utilization map: ResourceName -> Booking Count
    private Map<String, Integer> resourceUtilization;

    // Snapshot item records (non-sensitive summaries)
    private List<SnapshotItem> items;

    public BookingReportSnapshot() {
        this.generatedAt = LocalDateTime.now();
        this.resourceUtilization = new HashMap<>();
        this.items = new ArrayList<>();
    }

    public BookingReportSnapshot(String snapshotId, String generatedBy) {
        this();
        this.snapshotId = snapshotId;
        this.generatedBy = generatedBy;
    }

    public void addItem(String code, String resourceName, String user, String status, String slot) {
        this.items.add(new SnapshotItem(code, resourceName, user, status, slot));
    }

    // Static inner record/class for snapshot line items
    public static class SnapshotItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1002L;

        private final String bookingCode;
        private final String resourceName;
        private final String user;
        private final String status;
        private final String slotTime;

        public SnapshotItem(String bookingCode, String resourceName, String user, String status, String slotTime) {
            this.bookingCode = bookingCode;
            this.resourceName = resourceName;
            this.user = user;
            this.status = status;
            this.slotTime = slotTime;
        }

        public String getBookingCode() { return bookingCode; }
        public String getResourceName() { return resourceName; }
        public String getUser() { return user; }
        public String getStatus() { return status; }
        public String getSlotTime() { return slotTime; }
    }

    // Getters and Setters
    public String getSnapshotId() { return snapshotId; }
    public void setSnapshotId(String snapshotId) { this.snapshotId = snapshotId; }
    public String getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(String generatedBy) { this.generatedBy = generatedBy; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public int getTotalBookingsCount() { return totalBookingsCount; }
    public void setTotalBookingsCount(int totalBookingsCount) { this.totalBookingsCount = totalBookingsCount; }
    public int getConfirmedCount() { return confirmedCount; }
    public void setConfirmedCount(int confirmedCount) { this.confirmedCount = confirmedCount; }
    public int getPendingCount() { return pendingCount; }
    public void setPendingCount(int pendingCount) { this.pendingCount = pendingCount; }
    public int getEscalatedCount() { return escalatedCount; }
    public void setEscalatedCount(int escalatedCount) { this.escalatedCount = escalatedCount; }
    public int getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(int rejectedCount) { this.rejectedCount = rejectedCount; }
    public Map<String, Integer> getResourceUtilization() { return resourceUtilization; }
    public void setResourceUtilization(Map<String, Integer> resourceUtilization) { this.resourceUtilization = resourceUtilization; }
    public List<SnapshotItem> getItems() { return items; }
    public void setItems(List<SnapshotItem> items) { this.items = items; }
}
