package com.codefingers.FaceAuth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Local Quality class for face template quality metrics
 * Alternative to AWS Rekognition Quality if import issues occur
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaceQuality {

    /**
     * Brightness level (0-100)
     */
    private Float brightness;

    /**
     * Sharpness level (0-100)
     */
    private Float sharpness;

    /**
     * Overall quality score (0-100)
     */
    private Float overallScore;


    // Neue Methoden hinzufügen:
    public static FaceQuality fromValues(Float brightness, Float sharpness) {
        return FaceQuality.builder()
                .brightness(brightness != null ? brightness : 0.0f)
                .sharpness(sharpness != null ? sharpness : 0.0f)
                .overallScore(brightness != null && sharpness != null ?
                        (brightness + sharpness) / 2.0f : 0.0f)
                .build();
    }

    /**
     * Create default quality (for fallback)
     */

    public static FaceQuality defaultQuality() {
        return FaceQuality.builder()
                .brightness(50.0f)
                .sharpness(50.0f)
                .overallScore(50.0f)
                .build();
    }
    /**
     * Check if quality is acceptable
     */
    public boolean isAcceptable() {
        return brightness != null && brightness >= 30.0f &&
                sharpness != null && sharpness >= 30.0f;
    }

    /**
     * Get quality description
     */
    public String getDescription() {
        if (!isAcceptable()) {
            return "Poor Quality";
        }

        float avgScore = (brightness + sharpness) / 2.0f;

        if (avgScore >= 80) {
            return "Excellent Quality";
        } else if (avgScore >= 60) {
            return "Good Quality";
        } else {
            return "Fair Quality";
        }
    }

    /**
     * Get quality level as enum
     */
    public QualityLevel getLevel() {
        if (!isAcceptable()) {
            return QualityLevel.POOR;
        }

        float avgScore = (brightness + sharpness) / 2.0f;

        if (avgScore >= 80) {
            return QualityLevel.EXCELLENT;
        } else if (avgScore >= 60) {
            return QualityLevel.GOOD;
        } else {
            return QualityLevel.FAIR;
        }
    }

    /**
     * Quality level enumeration
     */
    public enum QualityLevel {
        POOR, FAIR, GOOD, EXCELLENT
    }
}