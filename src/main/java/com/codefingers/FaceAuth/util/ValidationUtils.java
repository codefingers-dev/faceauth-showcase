package com.codefingers.FaceAuth.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.regex.Pattern;



@Component
public class ValidationUtils {

    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }

        if (!PASSWORD_PATTERN.matcher(email.toLowerCase()).matches()) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
    }

    public void validateImage(MultipartFile image, long maxSize, String[] allowedFormats) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Image is required");
        }

        if (image.getSize() > maxSize) {
            throw new IllegalArgumentException(
                    String.format("Image size exceeds maximum allowed size of %d MB",
                            maxSize / 1024 / 1024));
        }

        String filename = image.getOriginalFilename();
        if (filename != null && !isAllowedFormat(filename, allowedFormats)) {
            throw new IllegalArgumentException(
                    "Invalid image format. Allowed: " + String.join(", ", allowedFormats));
        }
    }

    private boolean isAllowedFormat(String filename, String[] allowedFormats) {
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        for (String allowed : allowedFormats) {
            if (allowed.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPasswordValid(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    public static boolean isEmailValid(String email) {
        if (email == null) return false;
        return email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }
}
