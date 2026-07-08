package com.codefingers.FaceAuth.dto.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthenticationResult {

    // Core fields
    private boolean success;

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("refresh_token")
    private String refreshToken;

    @JsonProperty("token_type")
    private String tokenType = "Bearer";

    @JsonProperty("expires_in")
    private Long expiresIn; // Seconds until token expires

    // User info
    @JsonProperty("user_id")
    private String userId;

    private String username;
    private String email;
    private String[] roles;

    // Additional info
    private String message;

    @JsonProperty("error_code")
    private String errorCode;

    @JsonProperty("mfa_required")
    private Boolean mfaRequired;

    @JsonProperty("mfa_token")
    private String mfaToken; // Temporary token for MFA verification

    @JsonProperty("face_enrolled")
    private Boolean faceEnrolled;

    @JsonProperty("login_time")
    private LocalDateTime loginTime;

    @JsonProperty("session_id")
    private String sessionId;

    // OAuth2 specific
    private String scope;
    private String state;

    // Additional metadata
    private Map<String, Object> metadata;

    // Static factory methods for common responses
    public static AuthenticationResult success(String accessToken, String refreshToken, String userId) {
        return AuthenticationResult.builder()
                .success(true)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(userId)
                .loginTime(LocalDateTime.now())
                .build();
    }

    public static AuthenticationResult failure(String errorCode, String message) {
        return AuthenticationResult.builder()
                .success(false)
                .errorCode(errorCode)
                .message(message)
                .build();
    }

    public static AuthenticationResult mfaRequired(String mfaToken) {
        return AuthenticationResult.builder()
                .success(false)
                .mfaRequired(true)
                .mfaToken(mfaToken)
                .message("MFA verification required")
                .build();
    }
}