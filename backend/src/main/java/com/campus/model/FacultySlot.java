package com.campus.model;

/**
 * Subclass representing individual faculty consultation and office hours slots.
 * Demonstrates Topic 4: Inheritance and Polymorphism.
 */
public class FacultySlot extends Resource {

    private String facultyMentorName;
    private String domainSpecialization;

    public FacultySlot() {
        super();
        this.type = ResourceType.FACULTY_SLOT;
        this.requiresApproval = true;
        this.minSlotMinutes = 15;
        this.maxSlotMinutes = 120;
    }

    public FacultySlot(Long id, String name, String location, int capacity, String facultyMentorName, String domainSpecialization) {
        super(id, name, ResourceType.FACULTY_SLOT, location, capacity);
        this.facultyMentorName = facultyMentorName;
        this.domainSpecialization = domainSpecialization;
        this.requiresApproval = true;
    }

    @Override
    public Role getRequiredApproverRole() {
        return Role.FACULTY; // The respective faculty member approves their own slots
    }

    @Override
    public int getSlaHours() {
        return 24;
    }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("Mentor: %s | Specialization: %s | Office Desk",
                facultyMentorName != null ? facultyMentorName : name,
                domainSpecialization != null ? domainSpecialization : "Academic Advisory");
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        if (requestedCapacity > this.capacity) return -1.0;
        return 95.0; // Highly targeted 1-on-1 or small group advisory
    }

    public String getFacultyMentorName() { return facultyMentorName; }
    public void setFacultyMentorName(String facultyMentorName) { this.facultyMentorName = facultyMentorName; }
    public String getDomainSpecialization() { return domainSpecialization; }
    public void setDomainSpecialization(String domainSpecialization) { this.domainSpecialization = domainSpecialization; }
}
