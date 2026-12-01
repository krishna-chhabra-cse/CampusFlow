package com.campus.controller;

import com.campus.model.BookingReportSnapshot;
import com.campus.security.SecurityUser;
import com.campus.service.ReportService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'HOD', 'FACULTY')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * TOPIC 8: Export Bookings to CSV using File I/O
     */
    @GetMapping("/bookings/export-csv")
    public ResponseEntity<FileSystemResource> exportBookingsCsv() throws IOException {
        String path = "./reports/bookings_report_" + System.currentTimeMillis() + ".csv";
        File file = reportService.exportBookingsCsv(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file.getName())
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(new FileSystemResource(file));
    }

    /**
     * TOPIC 9: Serializes current state snapshot to disk via ObjectOutputStream.
     */
    @PostMapping("/snapshots/save")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOD')")
    public ResponseEntity<?> saveReportSnapshot(@AuthenticationPrincipal SecurityUser authUser) throws IOException {
        BookingReportSnapshot snapshot = reportService.generateSnapshot(authUser.getUsername());
        String filename = "./snapshots/snapshot_" + snapshot.getSnapshotId() + ".ser";
        File file = reportService.saveSnapshotToFile(snapshot, filename);

        return ResponseEntity.ok(Map.of(
                "message", "Report snapshot successfully serialized to disk",
                "snapshotId", snapshot.getSnapshotId(),
                "filePath", file.getAbsolutePath(),
                "totalBookings", snapshot.getTotalBookingsCount()
        ));
    }

    /**
     * TOPIC 9: Deserializes snapshot from disk via ObjectInputStream and returns verified payload.
     */
    @PostMapping("/snapshots/load")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOD')")
    public ResponseEntity<BookingReportSnapshot> loadReportSnapshot(@RequestParam("filePath") String filePath)
            throws IOException, ClassNotFoundException {
        BookingReportSnapshot snapshot = reportService.loadSnapshotFromFile(filePath);
        return ResponseEntity.ok(snapshot);
    }
}
