package com.campus.model;

/**
 * Subclass representing specialized AI/ML GPU compute instances.
 * Demonstrates Topic 4: Inheritance and Polymorphism.
 */
public class GPUResource extends Resource {

    private String gpuModel;
    private int vramGb;
    private int maxCoresPerJob;

    public GPUResource() {
        super();
        this.type = ResourceType.GPU_RESOURCE;
        this.requiresApproval = true;
    }

    public GPUResource(Long id, String name, String location, int capacity, String gpuModel, int vramGb) {
        super(id, name, ResourceType.GPU_RESOURCE, location, capacity);
        this.gpuModel = gpuModel;
        this.vramGb = vramGb;
        this.requiresApproval = true;
    }

    @Override
    public Role getRequiredApproverRole() {
        return Role.FACULTY; // Compute clusters reviewed by Lab/Research supervisor
    }

    @Override
    public int getSlaHours() {
        return 12; // 12-hour fast turnaround to prevent research stagnation
    }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("GPU Architecture: %s | VRAM: %d GB | Concurrency Slots: %d",
                gpuModel != null ? gpuModel : "NVIDIA Accelerated",
                vramGb > 0 ? vramGb : 80,
                capacity);
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        if (requestedCapacity > this.capacity) return -1.0;
        // Compute resources value high priority research heavily
        double base = 85.0;
        return highPriority ? base + 15.0 : base;
    }

    public String getGpuModel() { return gpuModel; }
    public void setGpuModel(String gpuModel) { this.gpuModel = gpuModel; }
    public int getVramGb() { return vramGb; }
    public void setVramGb(int vramGb) { this.vramGb = vramGb; }
    public int getMaxCoresPerJob() { return maxCoresPerJob; }
    public void setMaxCoresPerJob(int maxCoresPerJob) { this.maxCoresPerJob = maxCoresPerJob; }
}
