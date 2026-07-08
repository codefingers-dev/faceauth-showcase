package com.codefingers.FaceAuth.util;

import org.springframework.stereotype.Component;

@Component
public class ComparisonUtils {

    private static final double SIGNIFICANT_CHANGE_THRESHOLD = 10.0;
    private static final double STABLE_THRESHOLD = 1.0;

    public boolean isSignificantChange(double percentageChange) {
        return Math.abs(percentageChange) > SIGNIFICANT_CHANGE_THRESHOLD;
    }

    public String getChangeDescription(double percentageChange, boolean isIncrease) {
        if (Math.abs(percentageChange) < STABLE_THRESHOLD) {
            return "Stable";
        }

        return String.format("%s by %.1f%%",
                isIncrease ? "Increased" : "Decreased",
                Math.abs(percentageChange));
    }

    public String getTrendIndicator(double percentageChange) {
        if (percentageChange > SIGNIFICANT_CHANGE_THRESHOLD) return "📈";
        if (percentageChange < -SIGNIFICANT_CHANGE_THRESHOLD) return "📉";
        return "➡️";
    }

    public String getSignificanceLevel(double percentageChange) {
        double absChange = Math.abs(percentageChange);
        if (absChange > 50) return "CRITICAL";
        if (absChange > 25) return "HIGH";
        if (absChange > SIGNIFICANT_CHANGE_THRESHOLD) return "MODERATE";
        if (absChange > STABLE_THRESHOLD) return "LOW";
        return "NEGLIGIBLE";
    }
}