package com.campus.service;

import com.campus.exception.BookingConflictException;
import com.campus.exception.InvalidBookingException;
import com.campus.exception.ResourceNotFoundException;
import com.campus.model.*;
import com.campus.repository.ApprovalTaskRepository;
import com.campus.repository.BookingRepository;
import com.campus.repository.ResourceRepository;
import com.campus.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Core transactional booking service enforcing atomic conflict prevention.
 * Demonstrates:
 * - Topic 6: Custom Exception Handling
 * - Topic 10: Logging with SLF4J
 * - Topic 11: SQL Transactions with Row-Level Locking (Pessimistic Locking)
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final ResourceRepository resourceRepository;
    private final ApprovalTaskRepository approvalTaskRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public BookingService(BookingRepository bookingRepository,
                          ResourceRepository resourceRepository,
                          ApprovalTaskRepository approvalTaskRepository,
                          UserRepository userRepository,
                          AuditService auditService,
                          NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.resourceRepository = resourceRepository;
        this.approvalTaskRepository = approvalTaskRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    /**
     * Creates a new booking with ACID transaction isolation and database row locking.
     * Prevents race conditions and double-bookings.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Booking createBooking(Long resourceId, Long userId, String purpose,
                                 LocalDateTime startTime, LocalDateTime endTime, int attendeesCount) {
        log.info("Initiating booking request for Resource ID={}, User ID={}, Window=[{} to {}]",
                resourceId, userId, startTime, endTime);

        // 1. Validate Time Parameters
        if (startTime == null || endTime == null) {
            throw new InvalidBookingException("Start and End times must not be null.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidBookingException("End time must be strictly after start time.");
        }
        if (startTime.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new InvalidBookingException("Cannot create bookings in the past.");
        }

        // 2. Fetch User
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidBookingException("User not found with ID: " + userId));

        // 3. Acquire Pessimistic Row Lock on Resource (Topic 11)
        Resource resource = resourceRepository.findByIdForUpdate(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + resourceId));

        if (!resource.isActive()) {
            throw new InvalidBookingException("Resource is currently marked inactive or undergoing maintenance.");
        }

        if (attendeesCount > resource.getCapacity()) {
            throw new InvalidBookingException(String.format(
                    "Requested attendees (%d) exceeds resource maximum capacity (%d).",
                    attendeesCount, resource.getCapacity()));
        }

        Duration duration = Duration.between(startTime, endTime);
        if (duration.toMinutes() < resource.getMinSlotMinutes()) {
            throw new InvalidBookingException(String.format(
                    "Booking duration (%d mins) is below the required minimum slot of %d minutes.",
                    duration.toMinutes(), resource.getMinSlotMinutes()));
        }
        if (duration.toMinutes() > resource.getMaxSlotMinutes()) {
            throw new InvalidBookingException(String.format(
                    "Booking duration (%d mins) exceeds the maximum allowed slot of %d minutes.",
                    duration.toMinutes(), resource.getMaxSlotMinutes()));
        }

        // 4. Atomic Conflict Prevention Check (Topic 11)
        int conflicts = bookingRepository.countConflictingBookings(resourceId, startTime, endTime);
        if (conflicts > 0) {
            log.warn("CONFLICT DETECTED! Resource ID={} is already booked for the overlapping time window [{} - {}]. Conflicts count={}",
                    resourceId, startTime, endTime, conflicts);
            auditService.recordAudit("BOOKING_CONFLICT_ATTEMPT", "RESOURCE", String.valueOf(resourceId),
                    userId, user.getUsername(), "Attempted double-booking for window: " + startTime + " to " + endTime);
            throw new BookingConflictException(String.format(
                    "Resource '%s' is unavailable due to an existing booking overlapping between %s and %s.",
                    resource.getName(), startTime, endTime));
        }

        // 5. Evaluate Approval Hierarchy
        boolean autoConfirm = !resource.requiresApproval() || user.getRole() == Role.ADMIN;
        BookingStatus initialStatus = autoConfirm ? BookingStatus.CONFIRMED : BookingStatus.PENDING;

        // 6. Persist Booking
        Booking booking = new Booking(resourceId, userId, purpose, startTime, endTime, attendeesCount);
        booking.setStatus(initialStatus);
        Booking savedBooking = bookingRepository.save(booking);

        log.info("Booking created successfully: ID={}, Code={}, Status={}",
                savedBooking.getId(), savedBooking.getBookingCode(), savedBooking.getStatus());

        // 7. Route Approval Workflow if required
        if (!autoConfirm) {
            Role targetRole = resource.getRequiredApproverRole();
            int slaHours = resource.getSlaHours();
            LocalDateTime deadline = LocalDateTime.now().plusHours(slaHours);

            ApprovalTask task = new ApprovalTask(savedBooking.getId(), targetRole, deadline);
            approvalTaskRepository.save(task);

            log.info("Approval task created for Booking ID={}, assignedRole={}, SLA deadline={}",
                    savedBooking.getId(), targetRole, deadline);

            notificationService.notifyUser(userId, "Booking Submitted for Approval",
                    "Your booking for " + resource.getName() + " is pending review by " + targetRole +
                    ". SLA Deadline: " + deadline);
        } else {
            notificationService.notifyUser(userId, "Booking Confirmed Instantly",
                    "Your reservation for " + resource.getName() + " has been confirmed!");
        }

        // 8. Record Audit Trail
        auditService.recordAudit("CREATE_BOOKING", "BOOKING", savedBooking.getBookingCode(),
                userId, user.getUsername(), "Booked " + resource.getName() + " (" + initialStatus + ")");

        return savedBooking;
    }

    @Transactional
    public void cancelBooking(Long bookingId, Long requestingUserId, Role requestingRole) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (!booking.getUserId().equals(requestingUserId) && requestingRole != Role.ADMIN && requestingRole != Role.HOD) {
            throw new InvalidBookingException("You do not have permission to cancel this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidBookingException("Booking is already cancelled.");
        }

        bookingRepository.updateStatus(bookingId, BookingStatus.CANCELLED);
        log.info("Booking ID={} cancelled by User ID={}", bookingId, requestingUserId);

        auditService.recordAudit("CANCEL_BOOKING", "BOOKING", booking.getBookingCode(),
                requestingUserId, "User#" + requestingUserId, "Cancelled booking for Resource#" + booking.getResourceId());

        notificationService.notifyUser(booking.getUserId(), "Booking Cancelled",
                "Your booking (" + booking.getBookingCode() + ") has been cancelled.");
    }

    public List<Booking> getBookingsForUser(Long userId) {
        return bookingRepository.findByUserId(userId);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }
}
