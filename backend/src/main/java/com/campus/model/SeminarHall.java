package com.campus.model;

/**
 * Subclass representing large auditoriums and seminar halls.
 * Demonstrates Topic 4: Inheritance and Polymorphism.
 */
public class SeminarHall extends Resource {

    private boolean hasVideoConferencing;
    private boolean hasStageLighting;

    public SeminarHall() {
        super();
        this.type = ResourceType.SEMINAR_HALL;
    }

    public SeminarHall(Long id, String name, String location, int capacity, boolean hasVideoConferencing) {
        super(id, name, ResourceType.SEMINAR_HALL, location, capacity);
        this.hasVideoConferencing = hasVideoConferencing;
        this.requiresApproval = true;
    }

    @Override
    public Role getRequiredApproverRole() {
        return Role.HOD; // Seminar halls require direct HOD or Dean approval
    }

    @Override
    public int getSlaHours() {
        return 48; // 48-hour SLA for large institutional spaces
    }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("A/V & Streaming: %s | Stage & Audio: %s | High Capacity: %d",
                hasVideoConferencing ? "Enabled" : "Basic",
                hasStageLighting ? "Professional" : "Standard",
                capacity);
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        if (requestedCapacity > this.capacity) return -1.0;
        // Severe penalty if booking a 300-person auditorium for 10 people
        double wasteRatio = (double) (this.capacity - requestedCapacity) / this.capacity;
        return Math.max(10.0, 100.0 - (wasteRatio * 75.0));
    }

    public boolean isHasVideoConferencing() { return hasVideoConferencing; }
    public void setHasVideoConferencing(boolean hasVideoConferencing) { this.hasVideoConferencing = hasVideoConferencing; }
    public boolean isHasStageLighting() { return hasStageLighting; }
    public void setHasStageLighting(boolean hasStageLighting) { this.hasStageLighting = hasStageLighting; }
}
