package com.codefingers.FaceAuth.service;

import io.jsonwebtoken.Claims;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.List;
import java.util.Map;

public interface JwtService {
    // Token Generation
    String generateToken(String username);
    String generateToken(String username, Map<String, Object> extraClaims);
    String generateTokenWithRole(String username, String role);
    String generateRefreshToken(String username);

    // Token Extraction
    String extractUsername(String token);
    String extractEmail(String token);
    String extractTokenId(String token);
    List<String> extractRoles(String token);
    Claims extractAllClaims(String token);

    // Token Validation
    boolean isTokenValid(String token, UserDetails userDetails);
    boolean isTokenValid(String token);
    boolean isTokenExpired(String token);
    boolean isRefreshToken(String token);

    // Token Management
    String refreshToken(String refreshToken);
    long getTokenRemainingTime(String token);
    void revokeToken(String token);
    boolean isTokenRevoked(String token);
}