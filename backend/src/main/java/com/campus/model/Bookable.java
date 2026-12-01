package com.campus.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Interface representing any campus entity that can be scheduled/booked.
 * Demonstrates Topic 4: Interfaces and Polymorphism.
 */
public interface Bookable {

    Long getId();

    String getName();

    int getCapacity();

    boolean isAvailable(LocalDateTime startTime, LocalDateTime endTime);

    Duration getMinimumSlotDuration();

    Duration getMaximumSlotDuration();

    boolean validateSlotDuration(LocalDateTime startTime, LocalDateTime endTime);
}
