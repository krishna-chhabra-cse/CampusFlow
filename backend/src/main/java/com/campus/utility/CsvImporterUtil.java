package com.campus.utility;

import com.campus.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * File I/O Importer Utility.
 * Demonstrates Topic 8: Java File Handling using BufferedReader and FileReader.
 */
public class CsvImporterUtil {

    private static final Logger log = LoggerFactory.getLogger(CsvImporterUtil.class);

    /**
     * Parses a CSV file into a list of polymorphic Resource objects.
     */
    public static List<Resource> importResourcesFromCsv(File csvFile) throws IOException {
        List<Resource> resources = new ArrayList<>();
        if (!csvFile.exists()) {
            throw new IOException("CSV file not found: " + csvFile.getAbsolutePath());
        }

        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(csvFile));
            String line;
            boolean isFirstLine = true;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (isFirstLine) {
                    isFirstLine = false; // Skip CSV header
                    continue;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    Resource resource = parseCsvLineToResource(line);
                    if (resource != null) {
                        resources.add(resource);
                    }
                } catch (Exception ex) {
                    log.warn("Skipping invalid CSV line {}: {} (Error: {})", lineNumber, line, ex.getMessage());
                }
            }
            log.info("Successfully imported {} resources from {}", resources.size(), csvFile.getName());
            return resources;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    log.error("Error closing CSV reader: {}", e.getMessage());
                }
            }
        }
    }

    private static Resource parseCsvLineToResource(String line) {
        // Simple comma split handling quotes
        String[] tokens = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        if (tokens.length < 5) {
            throw new IllegalArgumentException("Expected at least 5 columns in resource CSV");
        }

        String name = cleanToken(tokens[0]);
        ResourceType type = ResourceType.valueOf(cleanToken(tokens[1]).toUpperCase());
        String location = cleanToken(tokens[2]);
        int capacity = Integer.parseInt(cleanToken(tokens[3]));
        String equipment = tokens.length > 4 ? cleanToken(tokens[4]) : "";
        boolean requiresApproval = tokens.length <= 5 || Boolean.parseBoolean(cleanToken(tokens[5]));

        // Polymorphic instantiations of Resource subclasses
        Resource res;
        switch (type) {
            case LABORATORY -> {
                Laboratory lab = new Laboratory(null, name, location, capacity, capacity);
                lab.setEquipmentDetails(equipment);
                lab.setRequiresApproval(requiresApproval);
                res = lab;
            }
            case SEMINAR_HALL -> {
                SeminarHall hall = new SeminarHall(null, name, location, capacity, true);
                hall.setEquipmentDetails(equipment);
                hall.setRequiresApproval(requiresApproval);
                res = hall;
            }
            case CLASSROOM -> {
                Classroom room = new Classroom(null, name, location, capacity, true);
                room.setEquipmentDetails(equipment);
                room.setRequiresApproval(requiresApproval);
                res = room;
            }
            case GPU_RESOURCE -> {
                GPUResource gpu = new GPUResource(null, name, location, capacity, "NVIDIA Enterprise", 48);
                gpu.setEquipmentDetails(equipment);
                gpu.setRequiresApproval(requiresApproval);
                res = gpu;
            }
            case FACULTY_SLOT -> {
                FacultySlot slot = new FacultySlot(null, name, location, capacity, name, "Academic Consultation");
                slot.setEquipmentDetails(equipment);
                slot.setRequiresApproval(requiresApproval);
                res = slot;
            }
            default -> throw new IllegalArgumentException("Unsupported resource type: " + type);
        }
        return res;
    }

    private static String cleanToken(String token) {
        if (token == null) return "";
        token = token.trim();
        if (token.startsWith("\"") && token.endsWith("\"") && token.length() >= 2) {
            token = token.substring(1, token.length() - 1);
        }
        return token.replace("\"\"", "\"");
    }
}
