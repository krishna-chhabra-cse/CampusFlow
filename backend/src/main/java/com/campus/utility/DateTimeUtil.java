package com.campus.utility;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Date and time helper utility demonstrating Java 8+ Date/Time API.
 */
public class DateTimeUtil {

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static String formatDateTime(LocalDateTime dt) {
        if (dt == null) return "";
        return dt.format(DATE_TIME_FORMATTER);
    }

    public static String formatDate(LocalDate d) {
        if (d == null) return "";
        return d.format(DATE_FORMATTER);
    }

    public static String formatTime(LocalTime t) {
        if (t == null) return "";
        return t.format(TIME_FORMATTER);
    }

    public static LocalDateTime parseDateTime(String str) {
        if (str == null || str.isBlank()) return null;
        if (str.length() == 16) {
            return LocalDateTime.parse(str, DATE_TIME_FORMATTER);
        }
        return LocalDateTime.parse(str, TIMESTAMP_FORMATTER);
    }

    public static LocalDateTime combine(LocalDate date, LocalTime time) {
        if (date == null || time == null) return null;
        return LocalDateTime.of(date, time);
    }

    public static boolean isOverlapping(LocalDateTime start1, LocalDateTime end1,
                                        LocalDateTime start2, LocalDateTime end2) {
        // True if (start1 < end2) and (end1 > start2)
        return start1.isBefore(end2) && end1.isAfter(start2);
    }
}
