package com.campus.utility;

import com.campus.model.AuditLog;
import com.campus.model.Booking;
import com.campus.model.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * File I/O Exporter Utility.
 * Demonstrates Topic 8: Java File Handling using BufferedWriter and FileWriter.
 */
public class CsvExporterUtil {

    private static final Logger log = LoggerFactory.getLogger(CsvExporterUtil.class);

    /**
     * Exports a list of bookings to a CSV file on disk.
     */
    public static File exportBookingsToCsv(List<Booking> bookings, String targetFilePath) throws IOException {
        File file = new File(targetFilePath);
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(file));
            // Write CSV Header
            writer.write("Booking ID,Booking Code,Resource,User ID,Purpose,Start Time,End Time,Attendees,Status,Created At");
            writer.newLine();

            for (Booking b : bookings) {
                String line = String.format("%d,\"%s\",\"%s\",%d,\"%s\",\"%s\",\"%s\",%d,%s,\"%s\"",
                        b.getId(),
                        escapeCsv(b.getBookingCode()),
                        escapeCsv(b.getResourceName() != null ? b.getResourceName() : "Resource #" + b.getResourceId()),
                        b.getUserId(),
                        escapeCsv(b.getPurpose()),
                        DateTimeUtil.formatDateTime(b.getStartTime()),
                        DateTimeUtil.formatDateTime(b.getEndTime()),
                        b.getAttendeesCount(),
                        b.getStatus(),
                        DateTimeUtil.formatDateTime(b.getCreatedAt()));
                writer.write(line);
                writer.newLine();
            }
            writer.flush();
            log.info("Successfully exported {} bookings to {}", bookings.size(), file.getAbsolutePath());
            return file;
        } catch (IOException e) {
            log.error("Failed to export bookings to CSV: {}", e.getMessage(), e);
            throw e;
        } finally {
            // Explicit finally block demonstrating traditional clean-up
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ex) {
                    log.warn("Error closing CSV writer: {}", ex.getMessage());
                }
            }
        }
    }

    /**
     * Exports audit logs to CSV for compliance inspections.
     */
    public static File exportAuditLogsToCsv(List<AuditLog> auditLogs, String targetFilePath) throws IOException {
        File file = new File(targetFilePath);
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("Audit ID,Action,Entity Type,Entity ID,Username,IP Address,Details,Timestamp");
            writer.newLine();

            for (AuditLog logItem : auditLogs) {
                String line = String.format("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"",
                        logItem.getId(),
                        escapeCsv(logItem.getAction()),
                        escapeCsv(logItem.getEntityType()),
                        escapeCsv(logItem.getEntityId()),
                        escapeCsv(logItem.getUsername()),
                        escapeCsv(logItem.getIpAddress()),
                        escapeCsv(logItem.getDetails()),
                        DateTimeUtil.formatDateTime(logItem.getTimestamp()));
                writer.write(line);
                writer.newLine();
            }
            return file;
        }
    }

    /**
     * Exports resource catalog to CSV.
     */
    public static File exportResourcesToCsv(List<Resource> resources, String targetFilePath) throws IOException {
        File file = new File(targetFilePath);
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("Resource ID,Name,Type,Location,Capacity,Active,Requires Approval,Equipment Details");
            writer.newLine();

            for (Resource r : resources) {
                String line = String.format("%d,\"%s\",%s,\"%s\",%d,%b,%b,\"%s\"",
                        r.getId(),
                        escapeCsv(r.getName()),
                        r.getType(),
                        escapeCsv(r.getLocation()),
                        r.getCapacity(),
                        r.isActive(),
                        r.requiresApproval(),
                        escapeCsv(r.getEquipmentDetails()));
                writer.write(line);
                writer.newLine();
            }
            return file;
        }
    }

    private static String escapeCsv(String input) {
        if (input == null) return "";
        return input.replace("\"", "\"\"");
    }
}
