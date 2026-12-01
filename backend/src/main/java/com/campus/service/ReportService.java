package com.campus.service;

import com.campus.model.Booking;
import com.campus.model.BookingReportSnapshot;
import com.campus.model.BookingStatus;
import com.campus.repository.BookingRepository;
import com.campus.repository.ResourceRepository;
import com.campus.utility.CsvExporterUtil;
import com.campus.utility.DateTimeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.*;

/**
 * Service for reporting, CSV export, and object snapshot serialization.
 * Demonstrates:
 * - Topic 8: Java File I/O
 * - Topic 9: Object Serialization and Deserialization (ObjectOutputStream / ObjectInputStream)
 */
@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final BookingRepository bookingRepository;
    private final ResourceRepository resourceRepository;

    public ReportService(BookingRepository bookingRepository, ResourceRepository resourceRepository) {
        this.bookingRepository = bookingRepository;
        this.resourceRepository = resourceRepository;
    }

    public File exportBookingsCsv(String filePath) throws IOException {
        List<Booking> bookings = bookingRepository.findAll();
        return CsvExporterUtil.exportBookingsToCsv(bookings, filePath);
    }

    // ==========================================
    // TOPIC 9: OBJECT SERIALIZATION & DESERIALIZATION
    // ==========================================

    /**
     * Constructs a serializable snapshot of the current allocation state.
     */
    public BookingReportSnapshot generateSnapshot(String generatedBy) {
        List<Booking> bookings = bookingRepository.findAll();
        String snapshotId = "SNAP-" + System.currentTimeMillis();

        BookingReportSnapshot snapshot = new BookingReportSnapshot(snapshotId, generatedBy);
        snapshot.setTotalBookingsCount(bookings.size());

        int confirmed = 0, pending = 0, escalated = 0, rejected = 0;
        Map<String, Integer> utilizationMap = new HashMap<>();

        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.CONFIRMED) confirmed++;
            else if (b.getStatus() == BookingStatus.PENDING) pending++;
            else if (b.getStatus() == BookingStatus.ESCALATED) escalated++;
            else if (b.getStatus() == BookingStatus.REJECTED) rejected++;

            String resName = b.getResourceName() != null ? b.getResourceName() : "Resource #" + b.getResourceId();
            utilizationMap.put(resName, utilizationMap.getOrDefault(resName, 0) + 1);

            snapshot.addItem(
                    b.getBookingCode(),
                    resName,
                    b.getUserName() != null ? b.getUserName() : "User #" + b.getUserId(),
                    b.getStatus().name(),
                    DateTimeUtil.formatDateTime(b.getStartTime()) + " -> " + DateTimeUtil.formatDateTime(b.getEndTime())
            );
        }

        snapshot.setConfirmedCount(confirmed);
        snapshot.setPendingCount(pending);
        snapshot.setEscalatedCount(escalated);
        snapshot.setRejectedCount(rejected);
        snapshot.setResourceUtilization(utilizationMap);

        log.info("Generated snapshot {}: total={}, confirmed={}, pending={}, escalated={}",
                snapshotId, bookings.size(), confirmed, pending, escalated);
        return snapshot;
    }

    /**
     * Serializes a BookingReportSnapshot to a binary file using ObjectOutputStream.
     */
    public File saveSnapshotToFile(BookingReportSnapshot snapshot, String filePath) throws IOException {
        File targetFile = new File(filePath);
        if (targetFile.getParentFile() != null && !targetFile.getParentFile().exists()) {
            targetFile.getParentFile().mkdirs();
        }

        ObjectOutputStream oos = null;
        try {
            FileOutputStream fos = new FileOutputStream(targetFile);
            oos = new ObjectOutputStream(fos);
            oos.writeObject(snapshot);
            oos.flush();
            log.info("Serialized BookingReportSnapshot [{}] to {}", snapshot.getSnapshotId(), targetFile.getAbsolutePath());
            return targetFile;
        } catch (IOException e) {
            log.error("Failed to serialize report snapshot: {}", e.getMessage(), e);
            throw e;
        } finally {
            if (oos != null) {
                try {
                    oos.close();
                } catch (IOException ex) {
                    log.warn("Error closing ObjectOutputStream: {}", ex.getMessage());
                }
            }
        }
    }

    /**
     * Deserializes a BookingReportSnapshot from a binary file using ObjectInputStream.
     */
    public BookingReportSnapshot loadSnapshotFromFile(String filePath) throws IOException, ClassNotFoundException {
        File sourceFile = new File(filePath);
        if (!sourceFile.exists()) {
            throw new FileNotFoundException("Snapshot binary file not found: " + filePath);
        }

        ObjectInputStream ois = null;
        try {
            FileInputStream fis = new FileInputStream(sourceFile);
            ois = new ObjectInputStream(fis);
            Object obj = ois.readObject();

            if (obj instanceof BookingReportSnapshot snapshot) {
                log.info("Successfully deserialized BookingReportSnapshot [{}] with {} items",
                        snapshot.getSnapshotId(), snapshot.getItems().size());
                return snapshot;
            } else {
                throw new InvalidObjectException("File does not contain a valid BookingReportSnapshot instance.");
            }
        } catch (IOException | ClassNotFoundException e) {
            log.error("Failed to deserialize snapshot from {}: {}", filePath, e.getMessage(), e);
            throw e;
        } finally {
            if (ois != null) {
                try {
                    ois.close();
                } catch (IOException ex) {
                    log.warn("Error closing ObjectInputStream: {}", ex.getMessage());
                }
            }
        }
    }

    /**
     * Analytics aggregate payload for charts and summaries.
     */
    public Map<String, Object> getAnalyticsSummary() {
        List<Booking> bookings = bookingRepository.findAll();
        List<com.campus.model.Resource> allResources = resourceRepository.findAll();
        Map<String, Object> metrics = new HashMap<>();

        int total = bookings.size();
        int confirmed = 0, pending = 0, escalated = 0, rejected = 0, cancelled = 0;
        Map<String, Integer> resCount = new HashMap<>();
        Set<Long> reservedResourceIds = new HashSet<>();

        for (Booking b : bookings) {
            switch (b.getStatus()) {
                case CONFIRMED -> {
                    confirmed++;
                    reservedResourceIds.add(b.getResourceId());
                }
                case PENDING -> {
                    pending++;
                    reservedResourceIds.add(b.getResourceId());
                }
                case ESCALATED -> {
                    escalated++;
                    reservedResourceIds.add(b.getResourceId());
                }
                case REJECTED -> rejected++;
                case CANCELLED -> cancelled++;
            }
            String rName = b.getResourceName() != null ? b.getResourceName() : "Resource #" + b.getResourceId();
            resCount.put(rName, resCount.getOrDefault(rName, 0) + 1);
        }

        int totalRes = allResources.size();
        int reservedRes = Math.min(totalRes, reservedResourceIds.size());
        int availableRes = Math.max(0, totalRes - reservedRes);
        int pendingAppr = pending + escalated;

        metrics.put("totalBookings", total);
        metrics.put("confirmed", confirmed);
        metrics.put("pending", pending);
        metrics.put("escalated", escalated);
        metrics.put("rejected", rejected);
        metrics.put("cancelled", cancelled);
        metrics.put("utilization", resCount);

        // Core 4 Dashboard Metrics (Section 4 Requirements)
        metrics.put("totalResources", totalRes);
        metrics.put("availableResources", availableRes);
        metrics.put("reservedResources", reservedRes);
        metrics.put("pendingApprovals", pendingAppr);

        return metrics;
    }
}
