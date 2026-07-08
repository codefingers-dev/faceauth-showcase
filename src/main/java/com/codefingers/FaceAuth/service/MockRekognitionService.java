
package com.codefingers.FaceAuth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mock RekognitionService - Runs without AWS
 * Activate with: spring.profiles.active=dev
 */
@Slf4j
@Service
@Profile("mock")
public class MockRekognitionService implements RekognitionService {

    private Map<String, String> faceDatabase = new HashMap<>();
    private boolean initialized = false;

    @PostConstruct
    public void initialize() {
        // NO AWS SDK initialization!
        log.info("===========================================");
        log.info("MOCK RekognitionService initialized");
        log.info("Running WITHOUT AWS - Perfect for testing!");
        log.info("===========================================");
        initialized = true;
    }

    public boolean checkLiveness(byte[] imageBytes) {
        log.debug("Mock liveness check for {} bytes", imageBytes != null ? imageBytes.length : 0);
        // Always return true for testing
        return imageBytes != null && imageBytes.length > 0;
    }

    public String indexFace(byte[] imageBytes, String userId) {
        log.info("Mock: Indexing face for user {}", userId);
        String faceId = "FACE_" + UUID.randomUUID().toString();
        faceDatabase.put(faceId, userId);
        log.info("Mock: Face indexed with ID: {}", faceId);
        return faceId;
    }

    public String searchFace(byte[] imageBytes) {
        log.info("Mock: Searching for face match");
        // For demo: return first user if exists
        if (!faceDatabase.isEmpty()) {
            String userId = faceDatabase.values().iterator().next();
            log.info("Mock: Found match for user {}", userId);
            return userId;
        }
        log.warn("Mock: No faces in database");
        return null;
    }

    public void deleteFace(String faceId) {
        log.info("Mock: Deleting face {}", faceId);
        faceDatabase.remove(faceId);
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("mode", "MOCK - No AWS Required");
        stats.put("initialized", initialized);
        stats.put("facesInDatabase", faceDatabase.size());
        stats.put("awsEnabled", false);
        return stats;
    }
}











