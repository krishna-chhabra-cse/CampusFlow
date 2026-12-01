package com.campus.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Abstract base class for all campus resources.
 * Demonstrates:
 * - Topic 3: Constructor Overloading
 * - Topic 4: Abstract Classes, Inheritance, and Interface Implementation
 */
public abstract class Resource implements Bookable, Approvable {

    protected Long id;
    protected String name;
    protected ResourceType type;
    protected String location;
    protected int capacity;
    protected boolean active;
    protected String equipmentDetails;
    protected boolean requiresApproval;
    protected int minSlotMinutes;
    protected int maxSlotMinutes;
    protected LocalDateTime createdAt;

    // ==========================================
    // TOPIC 3: CONSTRUCTOR OVERLOADING
    // ==========================================

    // Overloaded Constructor 1: Default constructor
    public Resource() {
        this.active = true;
        this.requiresApproval = true;
        this.minSlotMinutes = 30;
        this.maxSlotMinutes = 480;
        this.createdAt = LocalDateTime.now();
    }

    // Overloaded Constructor 2: Quick resource initialization
    public Resource(String name, ResourceType type, int capacity) {
        this();
        this.name = name;
        this.type = type;
        this.capacity = capacity;
        this.location = "Main Campus";
    }

    // Overloaded Constructor 3: Standard resource creation
    public Resource(Long id, String name, ResourceType type, String location, int capacity) {
        this(name, type, capacity);
        this.id = id;
        this.location = location;
    }

    // Overloaded Constructor 4: Comprehensive parameterized constructor
    public Resource(Long id, String name, ResourceType type, String location, int capacity,
                    boolean active, String equipmentDetails, boolean requiresApproval,
                    int minSlotMinutes, int maxSlotMinutes) {
        this(id, name, type, location, capacity);
        this.active = active;
        this.equipmentDetails = equipmentDetails;
        this.requiresApproval = requiresApproval;
        this.minSlotMinutes = minSlotMinutes;
        this.maxSlotMinutes = maxSlotMinutes;
    }

    // ==========================================
    // TOPIC 4: ABSTRACT METHODS
    // ==========================================

    /**
     * Abstract method: Subclasses must provide category-specific feature summary.
     */
    public abstract String getSpecificFeatureSummary();

    /**
     * Abstract method: Subclasses calculate heuristic fit score for automated allocation.
     */
    public abstract double calculateSuitabilityScore(int requestedCapacity, boolean highPriority);

    // ==========================================
    // BOOKABLE & APPROVABLE IMPLEMENTATION
    // ==========================================

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    @Override
    public boolean isAvailable(LocalDateTime startTime, LocalDateTime endTime) {
        return active && validateSlotDuration(startTime, endTime);
    }

    @Override
    public Duration getMinimumSlotDuration() {
        return Duration.ofMinutes(minSlotMinutes);
    }

    @Override
    public Duration getMaximumSlotDuration() {
        return Duration.ofMinutes(maxSlotMinutes);
    }

    @Override
    public boolean validateSlotDuration(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        Duration slot = Duration.between(startTime, endTime);
        return slot.compareTo(getMinimumSlotDuration()) >= 0 && slot.compareTo(getMaximumSlotDuration()) <= 0;
    }

    @Override
    public boolean requiresApproval() {
        return requiresApproval;
    }

    @Override
    public boolean requiresHodEscalation() {
        return true; // Default policy enables SLA escalation to HOD
    }

    // Getters and Setters
    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public ResourceType getType() { return type; }
    public void setType(ResourceType type) { this.type = type; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getEquipmentDetails() { return equipmentDetails; }
    public void setEquipmentDetails(String equipmentDetails) { this.equipmentDetails = equipmentDetails; }
    public void setRequiresApproval(boolean requiresApproval) { this.requiresApproval = requiresApproval; }
    public int getMinSlotMinutes() { return minSlotMinutes; }
    public void setMinSlotMinutes(int minSlotMinutes) { this.minSlotMinutes = minSlotMinutes; }
    public int getMaxSlotMinutes() { return maxSlotMinutes; }
    public void setMaxSlotMinutes(int maxSlotMinutes) { this.maxSlotMinutes = maxSlotMinutes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return String.format("[%s] %s (Cap: %d) at %s", type, name, capacity, location);
    }
}
