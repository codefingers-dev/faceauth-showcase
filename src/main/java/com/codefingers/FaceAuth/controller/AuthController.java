package com.codefingers.FaceAuth.controller;

import com.codefingers.FaceAuth.dto.result.UserRegistrationResult;
import com.codefingers.FaceAuth.entity.User;
import com.codefingers.FaceAuth.enums.UserStatus;
import com.codefingers.FaceAuth.repository.UserRepository;
import com.codefingers.FaceAuth.service.JwtService;
import com.codefingers.FaceAuth.service.RekognitionService;
import com.codefingers.FaceAuth.util.FaceValidationUtil;
import com.codefingers.FaceAuth.util.ImageResizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Face authentication endpoints backed by AWS Rekognition.
 *
 * Registration indexes the face into the Rekognition collection (IndexFaces);
 * login searches the collection (SearchFacesByImage). The OAuth2 login itself
 * runs through FaceAuthenticationProvider (see ADR-0001); these REST endpoints
 * cover direct registration and a convenience login for testing.
 *
 * The earlier local, privacy-first branch was removed - it was never fully
 * implemented (placeholder feature extraction). See ADR-0002.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class AuthController {

    private final JwtService jwtService;
    private final RekognitionService rekognitionService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    private FaceValidationUtil faceValidationUtil;

    @GetMapping("/")
    public String welcome() {
        return "FaceAuth API is running.";
    }

    /**
     * Register a new user with their face (AWS Rekognition).
     * Order: validate -> liveness -> duplicate check -> create user -> index face.
     */
    @PostMapping(value = "/register-face", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<?> registerWithFace(
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("face") MultipartFile faceImage) {

        log.info("Face registration for: {}", email);

        try {
            if (userRepository.existsByEmail(email)) {
                return registrationError(HttpStatus.CONFLICT, "Email already registered");
            }

            // Full face validation (format, size, quality). The image is downscaled
            // under Rekognition's 5MB limit inside the validation util.
            FaceValidationUtil.ValidationResult validation =
                    faceValidationUtil.validateFaceCompletely(faceImage);
            if (!validation.isValid()) {
                log.warn("Face validation failed for {}: {}", email, validation.getMessage());
                return registrationError(HttpStatus.BAD_REQUEST, validation.getMessage());
            }

            byte[] imageBytes = ImageResizer.ensureUnderLimit(faceImage.getBytes());

            if (!rekognitionService.checkLiveness(imageBytes)) {
                log.warn("Liveness check failed for {}", email);
                return registrationError(HttpStatus.BAD_REQUEST,
                        "Liveness check failed. Please use a clear, well-lit photo.");
            }

            // Reject if this face already exists in the collection
            String existingUserId = rekognitionService.searchFace(imageBytes);
            if (existingUserId != null) {
                log.warn("Face already registered for {} (user {})", email, existingUserId);
                return registrationError(HttpStatus.CONFLICT,
                        "Face already registered with another account");
            }

            // Create the user only after all checks pass
            User user = User.builder()
                    .id(UUID.randomUUID().toString())
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .firstName("User")
                    .lastName("User")
                    .createdAt(LocalDateTime.now())
                    .enabled(true)
                    .emailVerified(true)
                    .locked(false)
                    .faceEnrolled(false)
                    .twoFactorEnabled(false)
                    .status(UserStatus.ACTIVE)
                    .build();
            User savedUser = userRepository.save(user);

            // Index the face; if this fails, @Transactional rolls the user back
            String faceId = rekognitionService.indexFace(imageBytes, savedUser.getId());
            savedUser.setFaceId(faceId);
            savedUser.setFaceEnrolled(true);
            userRepository.save(savedUser);

            log.info("Face registration completed for {} (user {})", email, savedUser.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    UserRegistrationResult.builder()
                            .success(true)
                            .userId(savedUser.getId())
                            .email(savedUser.getEmail())
                            .faceId(faceId)
                            .message("Registration successful")
                            .token(jwtService.generateToken(savedUser.getEmail()))
                            .build());

        } catch (Exception e) {
            log.error("Registration failed for {}", email, e);
            return registrationError(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Registration failed: " + e.getMessage());
        }
    }

    /**
     * Convenience API login by face (AWS Rekognition). Returns a JWT on match.
     * Note: the OAuth2 face login runs through FaceAuthenticationProvider, not here.
     */
    @PostMapping(value = "/login-face", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> loginWithFace(@RequestParam("face") MultipartFile faceImage) {

        log.info("Face login attempt");

        try {
            byte[] imageBytes = ImageResizer.ensureUnderLimit(faceImage.getBytes());

            if (!rekognitionService.checkLiveness(imageBytes)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Liveness check failed"));
            }

            String userId = rekognitionService.searchFace(imageBytes);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Face not recognized"));
            }

            Optional<User> user = userRepository.findById(userId);
            if (user.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Face not recognized"));
            }

            log.info("Face login successful for {}", user.get().getEmail());
            return ResponseEntity.ok(Map.of(
                    "token", jwtService.generateToken(user.get().getEmail()),
                    "email", user.get().getEmail(),
                    "userId", user.get().getId(),
                    "message", "Face authentication successful"));

        } catch (Exception e) {
            log.error("Face login failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Face authentication failed"));
        }
    }

    private ResponseEntity<UserRegistrationResult> registrationError(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(
                UserRegistrationResult.builder().success(false).message(message).build());
    }
}