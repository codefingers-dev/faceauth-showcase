package com.codefingers.FaceAuth.security;

import com.codefingers.FaceAuth.entity.User;
import com.codefingers.FaceAuth.repository.UserRepository;
import com.codefingers.FaceAuth.service.RekognitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Authenticates a user by their face using AWS Rekognition.
 *
 * Flow: the live image is searched against the Rekognition collection
 * (searchFace). On a match, AWS returns the userId that was stored at
 * registration time (indexFace -> externalImageId). No password or
 * decryption key is required — the face alone both identifies and
 * authenticates the user.
 *
 * NOTE (ADR-0002): This is the cloud-matching variant (Option 1). Biometric
 * templates live in AWS, not locally — a deliberate trade-off of the
 * privacy-first design for a working end-to-end flow. The local encrypted
 * variant remains the architectural vision (see RekognitionService interface).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FaceAuthenticationProvider implements AuthenticationProvider {

    private final UserRepository userRepository;
    private final RekognitionService rekognitionService;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        FaceAuthenticationToken token = (FaceAuthenticationToken) authentication;
        byte[] faceImage = token.getFaceImage();

        if (faceImage == null || faceImage.length == 0) {
            throw new BadCredentialsException("A face image is required");
        }

        // 1. Optional liveness check (anti-spoofing gate)
        if (!rekognitionService.checkLiveness(faceImage)) {
            log.info("Face login rejected: liveness check failed");
            throw new BadCredentialsException("Invalid credentials");
        }

        // 2. Ask AWS Rekognition who this face belongs to
        String userId = rekognitionService.searchFace(faceImage);
        if (userId == null) {
            log.info("Face login failed: no matching face in collection");
            throw new BadCredentialsException("Invalid credentials");
        }

        // 3. Load the user the face maps to
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            // Face matched an id that no longer has a user record
            log.warn("Face matched userId {} but no user record exists", userId);
            throw new BadCredentialsException("Invalid credentials");
        }
        User user = userOpt.get();

        log.info("Face login succeeded for user {}", user.getId());

        // 4. Authenticated: principal = userId, no credentials retained
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));
        return new FaceAuthenticationToken(user.getId(), authorities);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return FaceAuthenticationToken.class.isAssignableFrom(authentication);
    }
}