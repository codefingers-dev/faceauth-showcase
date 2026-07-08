package com.codefingers.FaceAuth.util;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;

/**
 * Utility class for face validation operations
 * Handles pre-validation of faces before database operations
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FaceValidationUtil {

    private final RekognitionClient rekognitionClient;

    /**
     * Validates if image size is within AWS Rekognition limits
     */
    public boolean validateImageSize(byte[] imageBytes) {
        long maxSizeBytes = 15 * 1024 * 1024; // 15MB für Smartphone-Fotos
        if (imageBytes.length > maxSizeBytes) {
            log.warn("Image size {} exceeds maximum allowed size {}",
                    imageBytes.length, maxSizeBytes);
            return false;
        }
        return true;
    }

    /**
     * Validates image format
     */
    public boolean validateImageFormat(MultipartFile file) {
        String contentType = file.getContentType();
        boolean isValid = contentType != null &&
                (contentType.equals("image/jpeg") ||
                        contentType.equals("image/png") ||
                        contentType.equals("image/jpg"));

        if (!isValid) {
            log.warn("Invalid image format: {}", contentType);
        }
        return isValid;
    }

    /**
     * Validates if face can be properly detected and indexed
     * Pre-checks face quality, detectability and AWS requirements
     */
    public boolean validateFaceForIndexing(byte[] imageBytes) {
        try {
            SdkBytes imageData = SdkBytes.fromByteArray(imageBytes);

            DetectFacesRequest detectRequest = DetectFacesRequest.builder()
                    .image(Image.builder().bytes(imageData).build())
                    .attributes(Attribute.ALL)
                    .build();

            DetectFacesResponse response = rekognitionClient.detectFaces(detectRequest);

            if (response.faceDetails().isEmpty()) {
                log.warn("No faces detected in image");
                return false;
            }

            FaceDetail face = response.faceDetails().get(0);

            // Check minimum quality requirements
            if (face.quality().brightness() < 30.0f || face.quality().sharpness() < 5.0f) {
                log.warn("Face quality too low: brightness={}, sharpness={}",
                        face.quality().brightness(), face.quality().sharpness());
                return false;
            }

            // Check face size in image (should be reasonable)
            BoundingBox box = face.boundingBox();
            float faceArea = box.width() * box.height();
            if (faceArea < 0.01f) { // Face should be at least 1% of image
                log.warn("Face too small in image: area={}", faceArea);
                return false;
            }

            log.info("Face validation successful: quality={}/{}, area={}",
                    face.quality().brightness(), face.quality().sharpness(), faceArea);
            return true;

        } catch (RekognitionException e) {
            log.error("AWS Rekognition validation error: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.error("Face validation error", e);
            return false;
        }
    }

    /**
     * Validates all face requirements in one call
     */
    public ValidationResult validateFaceCompletely(MultipartFile faceImage) {


        try {

            // 1. Format check
            if (!validateImageFormat(faceImage)) {
                return ValidationResult.invalid("Invalid image format. Please use JPEG or PNG.");
            }

            byte[] imageBytes = com.codefingers.FaceAuth.util.ImageResizer.ensureUnderLimit(faceImage.getBytes());
            log.debug("DEBUG: image bytes after resize = {}", imageBytes.length);


            // 2. Size check
            if (!validateImageSize(imageBytes)) {
                return ValidationResult.invalid("Image too large. Maximum size is 5MB.");
            }

            // 3. Face quality check
            if (!validateFaceForIndexing(imageBytes)) {
                return ValidationResult.invalid("Face not suitable for registration. Please use a clear, well-lit frontal photo.");
            }

            return ValidationResult.valid();

        } catch (Exception e) {
            log.error("Complete face validation failed", e);
            return ValidationResult.invalid("Face validation failed: " + e.getMessage());
        }
    }

    /**
     * Result class for validation
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String message;

        private ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult invalid(String message) {
            return new ValidationResult(false, message);
        }

        public boolean isValid() {
            return valid;
        }

        public String getMessage() {
            return message;
        }
    }
}