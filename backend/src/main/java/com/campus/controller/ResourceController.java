package com.campus.controller;

import com.campus.model.Resource;
import com.campus.security.SecurityUser;
import com.campus.service.ResourceService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping
    public List<Resource> getAllResources() {
        return resourceService.getAllResources();
    }

    @GetMapping("/{id}")
    public Resource getResourceById(@PathVariable("id") Long id) {
        return resourceService.getResourceById(id);
    }

    /**
     * Demonstrates Topic 3: Dispatches to overloaded search methods based on provided parameters.
     */
    @GetMapping("/search")
    public List<Resource> searchResources(
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime start,
            @RequestParam(name = "end", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime end,
            @RequestParam(name = "minCapacity", required = false) Integer minCapacity
    ) {
        if (date != null && start != null && end != null && minCapacity != null) {
            return resourceService.searchResources(type, date, start, end, minCapacity);
        } else if (date != null && start != null && end != null) {
            return resourceService.searchResources(type, date, start, end);
        } else if (date != null) {
            return resourceService.searchResources(type, date);
        } else {
            return resourceService.searchResources(type);
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Resource createResource(@RequestBody Map<String, Object> payload,
                                   @AuthenticationPrincipal SecurityUser authUser) {
        String typeStr = (String) payload.getOrDefault("type", "LABORATORY");
        com.campus.model.ResourceType type = com.campus.model.ResourceType.valueOf(typeStr.toUpperCase());
        String name = (String) payload.get("name");
        String location = (String) payload.getOrDefault("location", "Main Campus");
        int capacity = Integer.parseInt(String.valueOf(payload.getOrDefault("capacity", 30)));
        boolean active = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("active", true)));
        boolean requiresApproval = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("requiresApproval", true)));
        int minSlot = Integer.parseInt(String.valueOf(payload.getOrDefault("minSlotMinutes", 30)));
        int maxSlot = Integer.parseInt(String.valueOf(payload.getOrDefault("maxSlotMinutes", 240)));
        String equipment = (String) payload.getOrDefault("equipmentDetails", "");

        Resource resource;
        switch (type) {
            case LABORATORY -> resource = new com.campus.model.Laboratory(null, name, location, capacity, capacity);
            case SEMINAR_HALL -> resource = new com.campus.model.SeminarHall(null, name, location, capacity, true);
            case CLASSROOM -> resource = new com.campus.model.Classroom(null, name, location, capacity, true);
            case GPU_RESOURCE -> resource = new com.campus.model.GPUResource(null, name, location, capacity, equipment, 80);
            case FACULTY_SLOT -> resource = new com.campus.model.FacultySlot(null, name, location, capacity, authUser.getUsername(), "Computer Science");
            default -> resource = new com.campus.model.Laboratory(null, name, location, capacity, capacity);
        }

        resource.setActive(active);
        resource.setEquipmentDetails(equipment);
        resource.setRequiresApproval(requiresApproval);
        resource.setMinSlotMinutes(minSlot);
        resource.setMaxSlotMinutes(maxSlot);

        return resourceService.createResource(resource, authUser.getUser().getId(), authUser.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Resource updateResource(@PathVariable("id") Long id,
                                   @RequestBody Map<String, Object> payload,
                                   @AuthenticationPrincipal SecurityUser authUser) {
        String typeStr = (String) payload.getOrDefault("type", "LABORATORY");
        com.campus.model.ResourceType type = com.campus.model.ResourceType.valueOf(typeStr.toUpperCase());
        String name = (String) payload.get("name");
        String location = (String) payload.getOrDefault("location", "Main Campus");
        int capacity = Integer.parseInt(String.valueOf(payload.getOrDefault("capacity", 30)));
        boolean active = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("active", true)));
        boolean requiresApproval = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("requiresApproval", true)));
        int minSlot = Integer.parseInt(String.valueOf(payload.getOrDefault("minSlotMinutes", 30)));
        int maxSlot = Integer.parseInt(String.valueOf(payload.getOrDefault("maxSlotMinutes", 240)));
        String equipment = (String) payload.getOrDefault("equipmentDetails", "");

        Resource resource;
        switch (type) {
            case LABORATORY -> resource = new com.campus.model.Laboratory(id, name, location, capacity, capacity);
            case SEMINAR_HALL -> resource = new com.campus.model.SeminarHall(id, name, location, capacity, true);
            case CLASSROOM -> resource = new com.campus.model.Classroom(id, name, location, capacity, true);
            case GPU_RESOURCE -> resource = new com.campus.model.GPUResource(id, name, location, capacity, equipment, 80);
            case FACULTY_SLOT -> resource = new com.campus.model.FacultySlot(id, name, location, capacity, authUser.getUsername(), "Computer Science");
            default -> resource = new com.campus.model.Laboratory(id, name, location, capacity, capacity);
        }

        resource.setId(id);
        resource.setActive(active);
        resource.setEquipmentDetails(equipment);
        resource.setRequiresApproval(requiresApproval);
        resource.setMinSlotMinutes(minSlot);
        resource.setMaxSlotMinutes(maxSlot);

        return resourceService.updateResource(resource, authUser.getUser().getId(), authUser.getUsername());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteResource(@PathVariable("id") Long id,
                                            @AuthenticationPrincipal SecurityUser authUser) {
        resourceService.deleteResource(id, authUser.getUser().getId(), authUser.getUsername());
        return ResponseEntity.ok(Map.of("message", "Resource deleted successfully", "id", id));
    }

    @GetMapping("/export-csv")
    public ResponseEntity<FileSystemResource> exportCsv() throws IOException {
        String path = "./reports/resources_catalog_" + System.currentTimeMillis() + ".csv";
        File file = resourceService.exportResourcesCsv(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file.getName())
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(new FileSystemResource(file));
    }

    @PostMapping("/import-csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> importCsv(@RequestParam("file") MultipartFile multipartFile,
                                       @AuthenticationPrincipal SecurityUser authUser) throws IOException {
        File tempFile = File.createTempFile("res_import_", ".csv");
        multipartFile.transferTo(tempFile);
        int count = resourceService.importResourcesFromCsv(tempFile, authUser.getUser().getId(), authUser.getUsername());
        tempFile.deleteOnExit();
        return ResponseEntity.ok(Map.of("message", "Successfully imported resources from CSV", "count", count));
    }
}
