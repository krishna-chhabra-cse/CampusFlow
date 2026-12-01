package com.campus.service;

import com.campus.model.Booking;
import com.campus.model.Resource;
import com.campus.model.ResourceType;
import com.campus.repository.BookingRepository;
import com.campus.repository.ResourceRepository;
import com.campus.utility.DateTimeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Intelligent allocation engine utilizing collections and optimization heuristics.
 * Demonstrates:
 * - Topic 4: Static Nested Class (AllocationCandidate)
 * - Topic 7: Collections Framework (ArrayList, HashMap, HashSet, PriorityQueue, Comparator)
 */
@Service
public class AllocationEngine {

    private static final Logger log = LoggerFactory.getLogger(AllocationEngine.class);

    private final ResourceRepository resourceRepository;
    private final BookingRepository bookingRepository;

    public AllocationEngine(ResourceRepository resourceRepository, BookingRepository bookingRepository) {
        this.resourceRepository = resourceRepository;
        this.bookingRepository = bookingRepository;
    }

    // ==========================================
    // TOPIC 4: STATIC NESTED CLASS
    // ==========================================

    /**
     * Nested class encapsulating candidate evaluation metrics.
     * Implements Comparable for priority-queue ranking.
     */
    public static class AllocationCandidate implements Comparable<AllocationCandidate> {
        private final Resource resource;
        private final double fitnessScore;
        private final int wastedSeats;
        private final boolean exactlyFits;

        public AllocationCandidate(Resource resource, int requestedAttendees, boolean isHighPriority) {
            this.resource = resource;
            this.wastedSeats = Math.max(0, resource.getCapacity() - requestedAttendees);
            this.exactlyFits = this.wastedSeats <= 5;
            // Higher score means better fit
            this.fitnessScore = resource.calculateSuitabilityScore(requestedAttendees, isHighPriority);
        }

        public Resource getResource() { return resource; }
        public double getFitnessScore() { return fitnessScore; }
        public int getWastedSeats() { return wastedSeats; }
        public boolean isExactlyFits() { return exactlyFits; }

        @Override
        public int compareTo(AllocationCandidate other) {
            // PriorityQueue orders by highest fitness score first
            return Double.compare(other.fitnessScore, this.fitnessScore);
        }

        @Override
        public String toString() {
            return String.format("Candidate[%s, score=%.2f, wastedSeats=%d]",
                    resource.getName(), fitnessScore, wastedSeats);
        }
    }

    // ==========================================
    // TOPIC 7: COLLECTIONS FRAMEWORK IMPLEMENTATION
    // ==========================================

    /**
     * Finds the single best-fit resource using PriorityQueue, HashMap, and HashSet.
     */
    public Optional<Resource> findBestFitResource(ResourceType type, int attendeesCount,
                                                 LocalDateTime start, LocalDateTime end,
                                                 boolean highPriority) {
        // Collection 1: ArrayList of all active resources
        List<Resource> allResources = resourceRepository.findAll();

        // Collection 2: HashMap for fast type & capacity indexing
        Map<ResourceType, List<Resource>> indexedByType = new HashMap<>();
        for (Resource r : allResources) {
            if (r.isActive()) {
                indexedByType.computeIfAbsent(r.getType(), k -> new ArrayList<>()).add(r);
            }
        }

        List<Resource> matchingResources = indexedByType.getOrDefault(type, Collections.emptyList());

        // Collection 3: HashSet to ensure uniqueness and track conflicting resource IDs
        Set<Long> occupiedResourceIds = new HashSet<>();
        for (Resource r : matchingResources) {
            int conflicts = bookingRepository.countConflictingBookings(r.getId(), start, end);
            if (conflicts > 0) {
                occupiedResourceIds.add(r.getId());
            }
        }

        // Collection 4: PriorityQueue ordered by candidate fitness score & waste minimization
        // Using custom Comparator as secondary safety
        Comparator<AllocationCandidate> candidateComparator = (c1, c2) -> {
            int scoreComp = Double.compare(c2.getFitnessScore(), c1.getFitnessScore());
            if (scoreComp != 0) return scoreComp;
            return Integer.compare(c1.getWastedSeats(), c2.getWastedSeats());
        };

        PriorityQueue<AllocationCandidate> candidateQueue = new PriorityQueue<>(candidateComparator);

        for (Resource r : matchingResources) {
            // Check if resource is free and large enough
            if (!occupiedResourceIds.contains(r.getId()) && r.getCapacity() >= attendeesCount) {
                AllocationCandidate candidate = new AllocationCandidate(r, attendeesCount, highPriority);
                candidateQueue.offer(candidate);
                log.debug("Evaluated allocation candidate: {}", candidate);
            }
        }

        if (candidateQueue.isEmpty()) {
            log.warn("No available resource candidate found for type={}, attendees={}, window=[{} to {}]",
                    type, attendeesCount, start, end);
            return Optional.empty();
        }

        AllocationCandidate best = candidateQueue.peek();
        log.info("Best candidate selected: {} (Ranked out of {} possibilities)",
                best.getResource().getName(), candidateQueue.size());
        return Optional.of(best.getResource());
    }

    public record RecommendationResult(
            Resource resource,
            double fitnessScore,
            int wastedSeats,
            String justification
    ) {}

    public Optional<RecommendationResult> getBestFitRecommendationDetails(ResourceType type, int attendeesCount,
                                                                         LocalDateTime start, LocalDateTime end,
                                                                         boolean highPriority) {
        List<Resource> allResources = resourceRepository.findAll();
        Map<ResourceType, List<Resource>> indexedByType = new HashMap<>();
        for (Resource r : allResources) {
            if (r.isActive()) {
                indexedByType.computeIfAbsent(r.getType(), k -> new ArrayList<>()).add(r);
            }
        }

        List<Resource> matchingResources = (type != null) ?
                indexedByType.getOrDefault(type, Collections.emptyList()) : allResources;

        Set<Long> occupiedResourceIds = new HashSet<>();
        for (Resource r : matchingResources) {
            int conflicts = bookingRepository.countConflictingBookings(r.getId(), start, end);
            if (conflicts > 0) {
                occupiedResourceIds.add(r.getId());
            }
        }

        Comparator<AllocationCandidate> candidateComparator = (c1, c2) -> {
            int scoreComp = Double.compare(c2.getFitnessScore(), c1.getFitnessScore());
            if (scoreComp != 0) return scoreComp;
            return Integer.compare(c1.getWastedSeats(), c2.getWastedSeats());
        };

        PriorityQueue<AllocationCandidate> candidateQueue = new PriorityQueue<>(candidateComparator);
        for (Resource r : matchingResources) {
            if (!occupiedResourceIds.contains(r.getId()) && r.getCapacity() >= attendeesCount) {
                candidateQueue.offer(new AllocationCandidate(r, attendeesCount, highPriority));
            }
        }

        if (candidateQueue.isEmpty()) {
            return Optional.empty();
        }

        AllocationCandidate best = candidateQueue.peek();
        String justification = String.format(
                "Optimal candidate selected by PriorityQueue Heuristic. Matches category %s with capacity %d (only %d unutilized seats for requested %d attendees). Suitability Score: %.1f/100. Zero overlapping conflicts detected in requested window.",
                best.getResource().getType(), best.getResource().getCapacity(), best.getWastedSeats(),
                attendeesCount, best.getFitnessScore()
        );

        return Optional.of(new RecommendationResult(best.getResource(), best.getFitnessScore(), best.getWastedSeats(), justification));
    }

    /**
     * Returns a ranked list of available resources meeting the criteria.
     */
    public List<AllocationCandidate> rankAvailableResources(ResourceType type, int attendeesCount,
                                                           LocalDateTime start, LocalDateTime end) {
        List<Resource> resources = (type != null) ?
                resourceRepository.findByType(type) : resourceRepository.findAll();

        PriorityQueue<AllocationCandidate> rankedQueue = new PriorityQueue<>();

        for (Resource r : resources) {
            if (r.isActive() && r.getCapacity() >= attendeesCount) {
                int conflicts = bookingRepository.countConflictingBookings(r.getId(), start, end);
                if (conflicts == 0) {
                    rankedQueue.offer(new AllocationCandidate(r, attendeesCount, false));
                }
            }
        }

        List<AllocationCandidate> sortedList = new ArrayList<>();
        while (!rankedQueue.isEmpty()) {
            sortedList.add(rankedQueue.poll());
        }
        return sortedList;
    }
}
