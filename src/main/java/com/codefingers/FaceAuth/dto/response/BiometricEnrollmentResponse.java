package com.codefingers.FaceAuth.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BiometricEnrollmentResponse {
    private String faceId;
    private boolean success;
    private double qualityScore;
    private double livenessScore;
    private LocalDateTime enrolledAt;
    private String message;
}
