package com.codefingers.FaceAuth.enums;

public enum RiskLevel {
    LOW("Low risk - Normal variation"),
    MEDIUM("Medium risk - Requires review"),
    HIGH("High risk - Possible duplicate"),
    CRITICAL("Critical - Likely same person");

    private final String description;

    RiskLevel(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static RiskLevel fromSimilarityScore(float score) {
        if (score >= 0.95f) return CRITICAL;
        if (score >= 0.85f) return HIGH;
        if (score >= 0.70f) return MEDIUM;
        return LOW;
    }
}
