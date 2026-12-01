package com.campus.model;

/**
 * Subclass representing lecture rooms and classrooms.
 * Demonstrates Topic 4: Inheritance and Polymorphism.
 */
public class Classroom extends Resource {

    private boolean smartBoardEquipped;
    private boolean lectureCaptureAvailable;

    public Classroom() {
        super();
        this.type = ResourceType.CLASSROOM;
        this.requiresApproval = false; // Classrooms can be auto-approved or faculty-reviewed
    }

    public Classroom(Long id, String name, String location, int capacity, boolean smartBoardEquipped) {
        super(id, name, ResourceType.CLASSROOM, location, capacity);
        this.smartBoardEquipped = smartBoardEquipped;
        this.requiresApproval = false;
    }

    @Override
    public Role getRequiredApproverRole() {
        return Role.FACULTY;
    }

    @Override
    public int getSlaHours() {
        return 12; // Fast 12-hour turnaround
    }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("Smart Board: %s | Lecture Capture: %s | Standard Seating",
                smartBoardEquipped ? "Installed" : "None",
                lectureCaptureAvailable ? "Active" : "None");
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        if (requestedCapacity > this.capacity) return -1.0;
        double wasteRatio = (double) (this.capacity - requestedCapacity) / this.capacity;
        return 100.0 - (wasteRatio * 50.0);
    }

    public boolean isSmartBoardEquipped() { return smartBoardEquipped; }
    public void setSmartBoardEquipped(boolean smartBoardEquipped) { this.smartBoardEquipped = smartBoardEquipped; }
    public boolean isLectureCaptureAvailable() { return lectureCaptureAvailable; }
    public void setLectureCaptureAvailable(boolean lectureCaptureAvailable) { this.lectureCaptureAvailable = lectureCaptureAvailable; }
}
