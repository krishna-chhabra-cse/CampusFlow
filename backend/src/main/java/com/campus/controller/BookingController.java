package com.campus.controller;

import com.campus.model.Booking;
import com.campus.model.Resource;
import com.campus.model.ResourceType;
import com.campus.security.SecurityUser;
import com.campus.service.AllocationEngine;
import com.campus.service.BookingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final AllocationEngine allocationEngine;

    public BookingController(BookingService bookingService, AllocationEngine allocationEngine) {
        this.bookingService = bookingService;
        this.allocationEngine = allocationEngine;
    }

    public record BookingRequest(
            Long resourceId,
            String purpose,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int attendeesCount
    ) {}

    public record RecommendationRequest(
            ResourceType type,
            int attendeesCount,
            LocalDateTime startTime,
            LocalDateTime endTime,
            boolean highPriority
    ) {}

    @PostMapping
    public ResponseEntity<Booking> createBooking(@RequestBody BookingRequest request,
                                                @AuthenticationPrincipal SecurityUser authUser) {
        Booking booking = bookingService.createBooking(
                request.resourceId(),
                authUser.getUser().getId(),
                request.purpose(),
                request.startTime(),
                request.endTime(),
                request.attendeesCount()
        );
        return ResponseEntity.ok(booking);
    }

    @PostMapping("/recommend-best-fit")
    public ResponseEntity<?> recommendBestFit(@RequestBody RecommendationRequest request) {
        return allocationEngine.getBestFitRecommendationDetails(
                request.type(),
                request.attendeesCount(),
                request.startTime(),
                request.endTime(),
                request.highPriority()
        ).map(ResponseEntity::ok)
         .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/my")
    public List<Booking> getMyBookings(@AuthenticationPrincipal SecurityUser authUser) {
        return bookingService.getBookingsForUser(authUser.getUser().getId());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HOD', 'FACULTY')")
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/{id}")
    public Booking getBookingById(@PathVariable("id") Long id) {
        return bookingService.getBookingById(id);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelBooking(@PathVariable("id") Long id,
                                           @AuthenticationPrincipal SecurityUser authUser) {
        bookingService.cancelBooking(id, authUser.getUser().getId(), authUser.getUser().getRole());
        return ResponseEntity.ok(Map.of("message", "Booking cancelled successfully", "id", id));
    }
}
