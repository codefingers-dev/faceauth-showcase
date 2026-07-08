package com.codefingers.FaceAuth.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Utility for date and time operations
 */
public final class DateTimeUtils {

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final DateTimeFormatter READABLE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private DateTimeUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Gets current timestamp
     */
    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    /**
     * Gets current UTC timestamp
     */
    public static Instant nowUtc() {
        return Instant.now();
    }

    /**
     * Converts to epoch milliseconds
     */
    public static long toEpochMilli(LocalDateTime dateTime) {
        return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * Checks if token/session is expired
     */
    public static boolean isExpired(LocalDateTime createdAt, long validityInMinutes) {
        return LocalDateTime.now().isAfter(createdAt.plusMinutes(validityInMinutes));
    }

    /**
     * Calculates time until expiry in seconds
     */
    public static long getSecondsUntilExpiry(LocalDateTime createdAt, long validityInMinutes) {
        LocalDateTime expiryTime = createdAt.plusMinutes(validityInMinutes);
        return ChronoUnit.SECONDS.between(LocalDateTime.now(), expiryTime);
    }

    /**
     * Formats datetime for display
     */
    public static String formatForDisplay(LocalDateTime dateTime) {
        if (dateTime == null) return "-";
        return dateTime.format(READABLE_FORMATTER);
    }

    /**
     * Formats for API response
     */
    public static String formatIso(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        return dateTime.format(ISO_FORMATTER);
    }

    /**
     * Checks if date is today
     */
    public static boolean isToday(LocalDateTime dateTime) {
        return dateTime.toLocalDate().equals(LocalDate.now());
    }

    /**
     * Gets start of current day
     */
    public static LocalDateTime startOfDay() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.DAYS);
    }
}