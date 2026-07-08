package com.codefingers.FaceAuth.service;

import org.springframework.context.annotation.Profile;

import java.util.Map;

/**
 * Interface for Face Recognition Service
 * Implementations: MockRekognitionService (dev) and AwsRekognitionService (aws)
 */


public interface RekognitionService {

    /**
     * Initialize the service (called by Spring @PostConstruct)
     */
    void initialize();

    /**
     * Check if the image contains a live face (anti-spoofing)
     * @param imageBytes The image data
     * @return true if face appears to be live, false otherwise
     */
    boolean checkLiveness(byte[] imageBytes);

    /**
     * Index a new face in the collection
     * @param imageBytes The face image data
     * @param userId The user ID to associate with this face
     * @return The face ID assigned by the recognition service
     */
    String indexFace(byte[] imageBytes, String userId);

    /**
     * Search for a matching face in the collection
     * @param imageBytes The face image to search for
     * @return The user ID if a match is found, null otherwise
     */
    String searchFace(byte[] imageBytes);

    /**
     * Delete a face from the collection
     * @param faceId The face ID to delete
     */
    void deleteFace(String faceId);


    /**
     * Get service statistics (optional - nur für Mock)
     * @return Map containing service stats
     */
    default Map<String, Object> getStats() {
        return Map.of(
                "mode", "Production",
                "initialized", true,
                "awsEnabled", true
        );
    }
}