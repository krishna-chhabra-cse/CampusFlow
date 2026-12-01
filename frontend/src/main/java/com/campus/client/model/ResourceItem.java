package com.campus.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ResourceItem {
    private Long id;
    private String name;
    private String type;
    private String location;
    private int capacity;
    private boolean active;
    private String equipmentDetails;
    private boolean requiresApproval;
    private int minSlotMinutes;
    private int maxSlotMinutes;

    public ResourceItem() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getEquipmentDetails() { return equipmentDetails; }
    public void setEquipmentDetails(String equipmentDetails) { this.equipmentDetails = equipmentDetails; }
    public boolean isRequiresApproval() { return requiresApproval; }
    public void setRequiresApproval(boolean requiresApproval) { this.requiresApproval = requiresApproval; }
    public int getMinSlotMinutes() { return minSlotMinutes; }
    public void setMinSlotMinutes(int minSlotMinutes) { this.minSlotMinutes = minSlotMinutes; }
    public int getMaxSlotMinutes() { return maxSlotMinutes; }
    public void setMaxSlotMinutes(int maxSlotMinutes) { this.maxSlotMinutes = maxSlotMinutes; }

    public String getAvailabilityStatus() {
        return active ? "Available" : "Under Maintenance";
    }

    @Override
    public String toString() {
        return name + " (" + type + ", Cap: " + capacity + ")";
    }
}
