package com.campus.model;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED,
    ESCALATED;

    public boolean isActive() {
        return this == PENDING || this == CONFIRMED || this == ESCALATED;
    }
}
