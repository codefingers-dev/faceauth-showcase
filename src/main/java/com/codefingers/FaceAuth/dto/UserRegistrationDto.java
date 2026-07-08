package com.codefingers.FaceAuth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * User Registration DTO - Enhanced version
 * Supports both traditional registration and biometric enrollment
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRegistrationDto {

    // ==================== CORE USER DATA ====================

    /**
     * ✅ NEU aus Version 2 - Optional username field
     */
    @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$",
            message = "Username can only contain letters, numbers, underscore and hyphen")
    private String username;  // Optional - kann auch aus Email generiert werden

    /**
     * ✅ BEHALTEN aus Version 1 - Email mit verbesserter Validierung
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255, message = "Email too long")
    private String email;

    /**
     * ✅ VERBESSERT aus beiden Versionen - Stärkere Password-Validierung
     */
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!]).*$",
            message = "Password must contain uppercase, lowercase, number and special character")
    private String password;

    /**
     * ✅ VERBESSERT aus Version 1 - Jetzt optional mit besserer Validierung
     */
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s-']+$", message = "First name contains invalid characters")
    private String firstName;

    /**
     * ✅ VERBESSERT aus Version 1 - Jetzt optional mit besserer Validierung
     */
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s-']+$", message = "Last name contains invalid characters")
    private String lastName;

    /**
     * ✅ BEHALTEN aus beiden Versionen - Phone number validation
     */
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$",
            message = "Invalid phone number format (use international format)")
    private String phoneNumber;

    // ==================== BIOMETRIC DATA ====================

    /**
     * ✅ NEU HINZUGEFÜGT - MultipartFile für direkten File-Upload
     * Wird bei Controller-Mapping verwendet
     */
    @JsonIgnore  // Nicht in JSON serialisieren
    private transient MultipartFile faceImage;

    /**
     * ✅ BEHALTEN aus Version 2 - Base64 String für JSON APIs
     * Alternative zu MultipartFile
     */
    @JsonProperty("faceImageBase64")
    @Size(max = 10485760, message = "Face image data too large")  // ~10MB nach Base64
    private String faceImageBase64;

    /**
     * ✅ NEU HINZUGEFÜGT - Biometric consent tracking
     */
    @JsonProperty("biometricConsent")
    private Boolean biometricConsent = false;

    // ==================== CONSENTS & AGREEMENTS ====================

    /**
     * ✅ VERBESSERT aus Version 1 - Jetzt mit @AssertTrue
     */
    @NotNull(message = "Terms acceptance is required")
    @AssertTrue(message = "You must accept the terms and conditions")
    @JsonProperty("acceptTerms")
    private Boolean acceptTerms = false;

    /**
     * ✅ NEU aus Version 2 - Marketing consent
     */
    @JsonProperty("marketingConsent")
    private Boolean marketingConsent = false;

    /**
     * ✅ NEU HINZUGEFÜGT - GDPR consent for EU users
     */
    @JsonProperty("gdprConsent")
    private Boolean gdprConsent = false;

    // ==================== ADDITIONAL METADATA ====================

    /**
     * ✅ NEU HINZUGEFÜGT - Registration source tracking
     */
    private String registrationSource;  // "web", "mobile", "api"

    /**
     * ✅ NEU HINZUGEFÜGT - Referral code
     */
    @Pattern(regexp = "^[A-Z0-9]{6,12}$", message = "Invalid referral code format")
    private String referralCode;

    /**
     * ✅ NEU HINZUGEFÜGT - Preferred language
     */
    @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$", message = "Invalid language code")
    private String preferredLanguage = "en";

    /**
     * ✅ NEU HINZUGEFÜGT - Client IP for security
     */
    @JsonIgnore
    private String clientIp;

    /**
     * ✅ NEU HINZUGEFÜGT - User agent for device tracking
     */
    @JsonIgnore
    private String userAgent;

    // ==================== CUSTOM GETTER/SETTER ====================

    /**
     * ✅ ANGEFORDERT - Custom getter für faceImage
     * Returns MultipartFile or converts from Base64 if needed
     */
    public MultipartFile getFaceImage() {
        if (this.faceImage != null) {
            return this.faceImage;
        }

        // Falls nur Base64 vorhanden, könnte man hier konvertieren
        // Aber normalerweise nutzt man entweder MultipartFile ODER Base64
        return null;
    }

    /**
     * ✅ ANGEFORDERT - Custom setter für faceImage
     */
    public void setFaceImage(MultipartFile faceImage) {
        this.faceImage = faceImage;
    }

    /**
     * ✅ NEU HINZUGEFÜGT - Convenience method to check if biometric data exists
     */
    @JsonIgnore
    public boolean hasBiometricData() {
        return (faceImage != null && !faceImage.isEmpty()) ||
                (faceImageBase64 != null && !faceImageBase64.isEmpty());
    }

    /**
     * ✅ NEU HINZUGEFÜGT - Get username or derive from email
     */
    public String getEffectiveUsername() {
        if (username != null && !username.isEmpty()) {
            return username;
        }
        // Derive from email (part before @)
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf("@"));
        }
        return null;
    }

    /**
     * ✅ NEU HINZUGEFÜGT - Validation helper
     */
    @JsonIgnore
    public boolean isComplete() {
        return email != null && !email.isEmpty() &&
                password != null && !password.isEmpty() &&
                Boolean.TRUE.equals(acceptTerms);
    }

    /**
     * ✅ NEU HINZUGEFÜGT - Mask sensitive data for logging
     */
    @Override
    public String toString() {
        return "UserRegistrationDto{" +
                "email='" + (email != null ? email.replaceAll("(?<=.{3}).(?=.*@)", "*") : null) + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", hasFaceImage=" + hasBiometricData() +
                ", acceptTerms=" + acceptTerms +
                ", biometricConsent=" + biometricConsent +
                '}';
    }
}