package com.codefingers.FaceAuth.entity;

import com.codefingers.FaceAuth.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;


import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * User entity for OAuth2 biometric authentication system
 * Implements UserDetails for Spring Security integration
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true),
        @Index(name = "idx_user_face_id", columnList = "face_id"),
        @Index(name = "idx_user_created_at", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"password"})
public class User implements UserDetails {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Column(unique = true, length = 30)
    private String username;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "face_enrolled", nullable = false)
    private Boolean faceEnrolled = Boolean.FALSE;

    @Column(name = "face_id", unique = true)
    private String faceId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    private Set<String> roles;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "locked", nullable = false)
    private boolean locked = false;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "two_factor_enabled", nullable = false)
    private boolean twoFactorEnabled = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deactivated_at")
    private LocalDateTime deactivatedAt;

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    @Column(name = "locked_at")
    private LocalDateTime lockedAt;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;


    @Column(name = "failed_login_attempts")
    private Integer failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "password_changed_at")
    private LocalDateTime passwordChangedAt;  // ← HINZUFÜGEN

    @Column(name = "email_verified_at")
    private LocalDateTime emailVerifiedAt;    // ← HINZUFÜGEN

    @Column(name = "biometric_enabled")
    private Boolean biometricEnabled = false;  // ← HINZUFÜGEN

    @Column(name = "mfa_enabled")
    private Boolean mfaEnabled = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status = UserStatus.PENDING_VERIFICATION;

    private String role = "USER";

    // UserDetails implementation

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
            return false;
        }
        return !locked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    // Helper methods
    public String getRole() {
        return role != null ? role : "USER";
    }

    public boolean isBiometricEnabled() {
        return biometricEnabled != null && biometricEnabled;
    }

    public Boolean getFaceEnrolled() {
        return faceEnrolled != null ? faceEnrolled : Boolean.FALSE;
    }

    public Boolean getMfaEnabled() {
        return mfaEnabled != null ? mfaEnabled : Boolean.FALSE;
    }

    public Integer getFailedLoginAttempts() {
        return failedLoginAttempts != null ? failedLoginAttempts : 0;
    }
    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    // In der User Entity am Ende vor der letzten }
    public Boolean getEmailVerified() {
        return emailVerified;  // Konvertiert primitiv zu Wrapper
    }

    // Alternative für konsistente Namensgebung:
    public boolean isEmailVerified() {
        return emailVerified;
    }

    // Füge auch diese nützlichen Helper-Methoden hinzu:
    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE && enabled && !locked;
    }

    public void lockAccount(int minutes) {
        this.locked = true;
        this.lockedAt = LocalDateTime.now();
        this.lockedUntil = LocalDateTime.now().plusMinutes(minutes);
    }

    public void unlockAccount() {
        this.locked = false;
        this.lockedAt = null;
        this.lockedUntil = null;
        this.failedLoginAttempts = 0;
    }
}