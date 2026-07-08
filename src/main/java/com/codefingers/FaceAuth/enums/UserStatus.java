package com.codefingers.FaceAuth.enums;


/**
 * User account status enumeration
 * Tracks the lifecycle and state of user accounts in the system
 */
public enum UserStatus {

    /**
     * User has registered but not yet verified their email
     */
    PENDING_VERIFICATION("pending_verification", "Account pending email verification"),

    /**
     * User has completed registration and verification
     */
    ACTIVE("active", "Account is active and fully functional"),

    /**
     * User account temporarily suspended (e.g., suspicious activity)
     */
    SUSPENDED("suspended", "Account temporarily suspended"),

    DEACTIVATED("deactivated", "Account deactivated"),

    /**
     * User account permanently banned
     */
    BANNED("banned", "Account permanently banned"),

    /**
     * User account locked after too many failed login attempts
     */
    LOCKED("locked", "Account locked due to security reasons"),

    /**
     * User has initiated account deletion
     */
    PENDING_DELETION("pending_deletion", "Account scheduled for deletion"),

    /**
     * User account deactivated (voluntary by user)
     */
    INACTIVE("inactive", "Account deactivated by user"),

    /**
     * User needs to complete MFA setup
     */
    MFA_REQUIRED("mfa_required", "Multi-factor authentication setup required");

    private final String code;
    private final String description;

    UserStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Check if user can perform login
     */
    public boolean canLogin() {
        return this == ACTIVE || this == MFA_REQUIRED;
    }

    /**
     * Check if user can update profile
     */
    public boolean canUpdateProfile() {
        return this == ACTIVE || this == PENDING_VERIFICATION || this == MFA_REQUIRED;
    }

    /**
     * Check if account is in a terminal state
     */
    public boolean isTerminal() {
        return this == BANNED || this == PENDING_DELETION;
    }

    /**
     * Get status from code string
     */
    public static UserStatus fromCode(String code) {
        for (UserStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown UserStatus code: " + code);
    }
}
