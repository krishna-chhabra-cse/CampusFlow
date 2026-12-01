package com.campus.model;

/**
 * Subclass representing specialized laboratory facilities.
 * Demonstrates Topic 4: Inheritance and Polymorphism.
 */
public class Laboratory extends Resource {

    private int workstationCount;
    private boolean hazardousMaterialAllowed;

    public Laboratory() {
        super();
        this.type = ResourceType.LABORATORY;
    }

    public Laboratory(Long id, String name, String location, int capacity, int workstationCount) {
        super(id, name, ResourceType.LABORATORY, location, capacity);
        this.workstationCount = workstationCount;
        this.requiresApproval = true;
    }

    @Override
    public Role getRequiredApproverRole() {
        return Role.FACULTY; // Lab bookings first reviewed by Lab In-Charge Faculty
    }

    @Override
    public int getSlaHours() {
        return 24; // 24-hour turnaround SLA
    }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("Lab Stations: %d | Hazardous Material: %s | Toolsets: %s",
                workstationCount > 0 ? workstationCount : capacity,
                hazardousMaterialAllowed ? "YES" : "NO",
                equipmentDetails != null ? equipmentDetails : "Standard");
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        if (requestedCapacity > this.capacity) return -1.0;
        double wasteRatio = (double) (this.capacity - requestedCapacity) / this.capacity;
        double baseScore = 100.0 - (wasteRatio * 40.0);
        return highPriority ? baseScore + 15.0 : baseScore;
    }

    public int getWorkstationCount() { return workstationCount; }
    public void setWorkstationCount(int workstationCount) { this.workstationCount = workstationCount; }
    public boolean isHazardousMaterialAllowed() { return hazardousMaterialAllowed; }
    public void setHazardousMaterialAllowed(boolean hazardousMaterialAllowed) { this.hazardousMaterialAllowed = hazardousMaterialAllowed; }
}
