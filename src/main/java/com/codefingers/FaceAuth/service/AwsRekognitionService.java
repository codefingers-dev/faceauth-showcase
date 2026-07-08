package com.codefingers.FaceAuth.service;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.PostConstruct;

@Slf4j
@Service
@Primary
public class AwsRekognitionService implements RekognitionService {

    // Injected from AwsConfig — the single, correctly-credentialed client
    private final RekognitionClient rekognitionClient;

    @Value("${aws.rekognition.collectionName:faceauth-collection}")
    private String collectionId;

    @Value("${aws.rekognition.confidence-threshold:90.0f}")
    private Float confidenceThreshold;

    public AwsRekognitionService(RekognitionClient rekognitionClient) {
        this.rekognitionClient = rekognitionClient;
    }

    @PostConstruct
    public void initialize() {
        // Client comes from AwsConfig; just ensure the collection exists
        initializeCollection();
    }



    // NEU: Separate Methode für Collection Setup
    private void initializeCollection() {
        if (rekognitionClient == null) return;

        try {
            CreateCollectionRequest request = CreateCollectionRequest.builder()
                    .collectionId(collectionId)
                    .build();
            rekognitionClient.createCollection(request);
            log.info("Created collection: {}", collectionId);
        } catch (ResourceAlreadyExistsException e) {
            log.info("Collection already exists: {}", collectionId);
        } catch (Exception e) {
            log.warn("Could not initialize collection: {}. Will retry on first use.", e.getMessage());
        }
    }

    // GEÄNDERT: Füge Null-Check hinzu
    public String indexFace(byte[] imageBytes, String userId) {
        // NEU: Prüfe ob Service verfügbar
        if (rekognitionClient == null) {
            log.error("AWS Rekognition not initialized - cannot index face");
            throw new RuntimeException("AWS Rekognition service unavailable");
        }

        try {
            IndexFacesRequest request = IndexFacesRequest.builder()
                    .collectionId(collectionId)
                    .image(Image.builder()
                            .bytes(SdkBytes.fromByteArray(imageBytes))
                            .build())
                    .externalImageId(userId)
                    .maxFaces(1)
                    .qualityFilter(QualityFilter.HIGH)
                    .detectionAttributes(Attribute.ALL)
                    .build();

            IndexFacesResponse response = rekognitionClient.indexFaces(request);

            if (!response.faceRecords().isEmpty()) {
                String faceId = response.faceRecords().get(0).face().faceId();
                log.info("Indexed face with ID: {} for user: {}", faceId, userId);
                return faceId;
            }

            throw new RuntimeException("No face detected in image");

        } catch (Exception e) {
            log.error("Failed to index face", e);
            throw new RuntimeException("Face indexing failed: " + e.getMessage());
        }
    }

    // GEÄNDERT: Füge Null-Check hinzu
    public String searchFace(byte[] imageBytes) {
        // NEU: Prüfe ob Service verfügbar
        if (rekognitionClient == null) {
            log.error("AWS Rekognition not initialized - cannot search face");
            return null;
        }

        try {
            SearchFacesByImageRequest request = SearchFacesByImageRequest.builder()
                    .collectionId(collectionId)
                    .image(Image.builder()
                            .bytes(SdkBytes.fromByteArray(imageBytes))
                            .build())
                    .maxFaces(1)
                    .faceMatchThreshold(confidenceThreshold)
                    .build();

            SearchFacesByImageResponse response = rekognitionClient.searchFacesByImage(request);

            if (!response.faceMatches().isEmpty()) {
                FaceMatch match = response.faceMatches().get(0);
                Float similarity = match.similarity();
                String externalImageId = match.face().externalImageId();

                log.info("Face matched with {}% confidence for user: {}", similarity, externalImageId);
                return externalImageId;
            }

            return null; // No match found

        } catch (Exception e) {
            log.error("Face search failed", e);
            return null;
        }
    }

    // GEÄNDERT: Füge Null-Check hinzu
    public boolean checkLiveness(byte[] imageBytes) {
        // NEU: Prüfe ob Service verfügbar
        if (rekognitionClient == null) {
            log.warn("AWS Rekognition not initialized - skipping liveness check");
            return true; // Default to true in degraded mode
        }

        try {
            DetectFacesRequest request = DetectFacesRequest.builder()
                    .image(Image.builder()
                            .bytes(SdkBytes.fromByteArray(imageBytes))
                            .build())
                    .attributes(Attribute.ALL)
                    .build();

            DetectFacesResponse response = rekognitionClient.detectFaces(request);

            if (!response.faceDetails().isEmpty()) {
                FaceDetail face = response.faceDetails().get(0);

                boolean eyesOpen = face.eyesOpen().value() && face.eyesOpen().confidence() > 90;
                boolean goodQuality = face.quality().brightness() > 20 &&
                        face.quality().sharpness() > 20;
                boolean notOccluded = !face.sunglasses().value() &&
                        face.sunglasses().confidence() > 90;

                boolean isLive = eyesOpen && goodQuality && notOccluded;

                log.info("Liveness check: Eyes open={}, Quality={}, Not occluded={}, Result={}",
                        eyesOpen, goodQuality, notOccluded, isLive);

                return isLive;
            }

            return false;

        } catch (Exception e) {
            log.error("Liveness check failed", e);
            return false;
        }
    }

    // NEU: Helper Methode um zu prüfen ob Service verfügbar ist
    public boolean isAvailable() {
        return rekognitionClient != null;
    }

    @Override
    public void deleteFace(String faceId) {
        if (rekognitionClient == null) {
            log.error("AWS Rekognition not initialized - cannot delete face");
            return;
        }

        try {
            DeleteFacesRequest request = DeleteFacesRequest.builder()
                    .collectionId(collectionId)
                    .faceIds(faceId)
                    .build();

            DeleteFacesResponse response = rekognitionClient.deleteFaces(request);
            log.info("Deleted {} faces", response.deletedFaces().size());

        } catch (Exception e) {
            log.error("Failed to delete face: {}", faceId, e);
        }
    }
}

