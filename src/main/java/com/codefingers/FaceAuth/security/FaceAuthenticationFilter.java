package com.codefingers.FaceAuth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.util.Base64;

/**
 * Processes a face login submitted as a normal form POST to /login.
 *
 * Field:
 *   faceImage - a data-URL / base64 string of the captured image (the sole
 *               authentication factor)
 *
 * Face-only authentication (ADR-0002): AWS Rekognition's SearchFacesByImage
 * both identifies and authenticates the user, so no email or password is
 * required. The image is sent base64-encoded in a regular form field (not
 * multipart), which keeps it readable here without a multipart resolver in the
 * security chain and is forward-compatible with the webcam (which also produces
 * a base64 data URL).
 */
public class FaceAuthenticationFilter extends AbstractAuthenticationProcessingFilter {

    public FaceAuthenticationFilter(AuthenticationManager authenticationManager) {
        super(new AntPathRequestMatcher("/login", "POST"), authenticationManager);
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
            throws AuthenticationException {

        String faceB64 = request.getParameter("faceImage");

        if (faceB64 == null || faceB64.isBlank()) {
            throw new BadCredentialsException("A face image is required");
        }

        byte[] faceImage;
        try {
            // Strip an optional "data:image/...;base64," prefix
            int comma = faceB64.indexOf(',');
            String pure = comma >= 0 ? faceB64.substring(comma + 1) : faceB64;
            faceImage = Base64.getDecoder().decode(pure);
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid face image encoding");
        }

        // Face-only: email/password no longer collected. Passing null keeps the
        // existing 3-arg constructor; the provider reads only getFaceImage().
        // TODO(ADR-0002 cleanup): replace with a dedicated FaceAuthenticationToken(byte[]) ctor.
        FaceAuthenticationToken token = new FaceAuthenticationToken(null, null, faceImage);
        return this.getAuthenticationManager().authenticate(token);
    }
}