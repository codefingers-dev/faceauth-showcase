package com.codefingers.FaceAuth.dto.result;

import com.codefingers.FaceAuth.dto.user.UserProfileDto;
import com.codefingers.FaceAuth.entity.User;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserRegistrationResult {

    private boolean success;
    private String userId;
    private String username;
    private String email;
    private String message;
    private String errorCode;
    private String verificationToken;
    private String faceId;
    private String token;
    private UserProfileDto user;

    // Convenience methods
    public static UserRegistrationResult createSuccess(User user, String message) {
        return UserRegistrationResult.builder()
                .success(true)
                .userId(user.getId().toString())
                .username(user.getUsername())
                .email(user.getEmail())
                .message(message)
                .build();
    }

    public static UserRegistrationResult createError(String errorCode, String message) {
        return UserRegistrationResult.builder()
                .success(false)
                .errorCode(errorCode)
                .message(message)
                .build();
    }
}