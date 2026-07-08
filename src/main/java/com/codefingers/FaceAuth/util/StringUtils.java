package com.codefingers.FaceAuth.util;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Utility class for common string operations
 */
public final class StringUtils {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");

    private static final String ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private StringUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Generates a unique Face ID
     */
    public static String generateFaceId() {
        return "FACE_" + UUID.randomUUID().toString()
                .replace("-", "")
                .toUpperCase()
                .substring(0, 32);
    }

    /**
     * Generates a session ID
     */
    public static String generateSessionId() {
        return "SID_" + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * Generates a random verification code
     */
    public static String generateVerificationCode(int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(ALPHANUMERIC.charAt(RANDOM.nextInt(ALPHANUMERIC.length())));
        }
        return code.toString();
    }

    /**
     * Sanitizes email to lowercase and trimmed
     */
    public static String sanitizeEmail(String email) {
        if (email == null) return null;
        return email.trim().toLowerCase();
    }

    /**
     * Validates email format
     */
    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        return EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Checks if string is null or blank
     */
    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Masks sensitive data (shows only first and last parts)
     */
    public static String maskSensitiveData(String data, int visibleChars) {
        if (data == null || data.length() <= visibleChars * 2) {
            return "****";
        }
        return data.substring(0, visibleChars) +
                "****" +
                data.substring(data.length() - visibleChars);
    }

    /**
     * Truncates string to max length with ellipsis
     */
    public static String truncate(String str, int maxLength) {
        if (str == null || str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 3) + "...";
    }
}