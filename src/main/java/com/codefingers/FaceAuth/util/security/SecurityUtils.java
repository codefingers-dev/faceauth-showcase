package com.codefingers.FaceAuth.util.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Security utility for hashing, encryption, and token generation
 */
public final class SecurityUtils {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String HMAC_SHA256 = "HmacSHA256";

    private SecurityUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Generates secure random token
     */
    public static String generateSecureToken(int length) {
        byte[] bytes = new byte[length];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Generates API key
     */
    public static String generateApiKey() {
        return "fauth_" + generateSecureToken(32);
    }

    /**
     * Creates SHA-256 hash
     */
    public static String sha256(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }

    /**
     * Creates HMAC signature
     */
    public static String createHmacSignature(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(secretKey);
            byte[] hmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hmac);
        } catch (Exception e) {
            throw new RuntimeException("HMAC generation failed", e);
        }
    }

    /**
     * Verifies HMAC signature
     */
    public static boolean verifyHmacSignature(String data, String signature, String secret) {
        String computedSignature = createHmacSignature(data, secret);
        return computedSignature.equals(signature);
    }

    /**
     * Masks token for logging (shows only last 4 chars)
     */
    public static String maskToken(String token) {
        if (token == null || token.length() < 8) {
            return "****";
        }
        return "*****" + token.substring(token.length() - 4);
    }

    /**
     * Generates OTP code
     */
    public static String generateOTP(int length) {
        StringBuilder otp = new StringBuilder();
        for (int i = 0; i < length; i++) {
            otp.append(SECURE_RANDOM.nextInt(10));
        }
        return otp.toString();
    }

    /**
     * Sanitizes input to prevent injection
     */
    public static String sanitizeInput(String input) {
        if (input == null) return null;

        // Remove potential SQL/Script injection patterns
        return input.replaceAll("[<>\"'%;()&+]", "")
                .trim();
    }
}
