package com.campus.service;

import com.campus.exception.ResourceNotFoundException;
import com.campus.model.*;
import com.campus.repository.BookingRepository;
import com.campus.repository.ResourceRepository;
import com.campus.utility.CsvExporterUtil;
import com.campus.utility.CsvImporterUtil;
import com.campus.utility.DateTimeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service managing resource discovery and lifecycle.
 * Demonstrates Topic 3: Method Overloading.
 */
@Service
public class ResourceService {

    private static final Logger log = LoggerFactory.getLogger(ResourceService.class);

    private final ResourceRepository resourceRepository;
    private final BookingRepository bookingRepository;
    private final AuditService auditService;

    public ResourceService(ResourceRepository resourceRepository,
                           BookingRepository bookingRepository,
                           AuditService auditService) {
        this.resourceRepository = resourceRepository;
        this.bookingRepository = bookingRepository;
        this.auditService = auditService;
    }

    public List<Resource> getAllResources() {
        return resourceRepository.findAll();
    }

    public Resource getResourceById(Long id) {
        return resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + id));
    }

    // ==========================================
    // TOPIC 3: METHOD OVERLOADING
    // ==========================================

    /**
     * Overloaded Search 1: Filter purely by resource category type.
     */
    public List<Resource> searchResources(String type) {
        log.debug("searchResources(type={})", type);
        if (type == null || type.isBlank() || type.equalsIgnoreCase("ALL")) {
            return resourceRepository.findAll();
        }
        ResourceType resType = ResourceType.valueOf(type.trim().toUpperCase());
        return resourceRepository.findByType(resType);
    }

    /**
     * Overloaded Search 2: Filter by resource category and targeted day.
     */
    public List<Resource> searchResources(String type, LocalDate date) {
        log.debug("searchResources(type={}, date={})", type, date);
        // By default, checks standard working hours 08:00 to 18:00
        LocalTime defaultStart = LocalTime.of(8, 0);
        LocalTime defaultEnd = LocalTime.of(18, 0);
        return searchResources(type, date, defaultStart, defaultEnd);
    }

    /**
     * Overloaded Search 3: Filter by category, date, and specific start/end time window.
     */
    public List<Resource> searchResources(String type, LocalDate date, LocalTime start, LocalTime end) {
        log.debug("searchResources(type={}, date={}, start={}, end={})", type, date, start, end);
        return searchResources(type, date, start, end, 1);
    }

    /**
     * Overloaded Search 4: Comprehensive search with category, date, time window, and minimum capacity.
     */
    public List<Resource> searchResources(String type, LocalDate date, LocalTime start, LocalTime end, int minCapacity) {
        log.info("Executing comprehensive search: type={}, date={}, window=[{} - {}], minCapacity={}",
                type, date, start, end, minCapacity);

        List<Resource> baseList = searchResources(type);
        List<Resource> filtered = new ArrayList<>();

        LocalDateTime windowStart = (date != null && start != null) ? LocalDateTime.of(date, start) : null;
        LocalDateTime windowEnd = (date != null && end != null) ? LocalDateTime.of(date, end) : null;

        for (Resource res : baseList) {
            if (!res.isActive()) continue;
            if (res.getCapacity() < minCapacity) continue;

            if (windowStart != null && windowEnd != null) {
                int conflictCount = bookingRepository.countConflictingBookings(res.getId(), windowStart, windowEnd);
                if (conflictCount > 0) {
                    continue; // Skip occupied resources
                }
            }
            filtered.add(res);
        }
        return filtered;
    }

    // ==========================================
    // MANAGEMENT & I/O OPERATIONS
    // ==========================================

    public Resource createResource(Resource resource, Long adminUserId, String adminUsername) {
        Resource created = resourceRepository.save(resource);
        auditService.recordAudit("CREATE_RESOURCE", "RESOURCE", String.valueOf(created.getId()),
                adminUserId, adminUsername, "Created resource: " + created.getName() + " (" + created.getType() + ")");
        log.info("Admin {} created resource: ID={}, Name={}", adminUsername, created.getId(), created.getName());
        return created;
    }

    public Resource updateResource(Resource resource, Long adminUserId, String adminUsername) {
        resourceRepository.update(resource);
        auditService.recordAudit("UPDATE_RESOURCE", "RESOURCE", String.valueOf(resource.getId()),
                adminUserId, adminUsername, "Updated resource details for: " + resource.getName());
        return resource;
    }

    public void deleteResource(Long id, Long adminUserId, String adminUsername) {
        resourceRepository.delete(id);
        auditService.recordAudit("DELETE_RESOURCE", "RESOURCE", String.valueOf(id),
                adminUserId, adminUsername, "Deleted resource with ID: " + id);
    }

    public File exportResourcesCsv(String filePath) throws IOException {
        List<Resource> resources = resourceRepository.findAll();
        return CsvExporterUtil.exportResourcesToCsv(resources, filePath);
    }

    public int importResourcesFromCsv(File csvFile, Long adminUserId, String adminUsername) throws IOException {
        List<Resource> parsed = CsvImporterUtil.importResourcesFromCsv(csvFile);
        int count = 0;
        for (Resource r : parsed) {
            resourceRepository.save(r);
            count++;
        }
        auditService.recordAudit("IMPORT_RESOURCES_CSV", "RESOURCE", "BULK",
                adminUserId, adminUsername, "Imported " + count + " resources from " + csvFile.getName());
        return count;
    }
}
