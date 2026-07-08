package com.codefingers.FaceAuth.service.impl;

import com.codefingers.FaceAuth.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JwtServiceImpl implements JwtService {

    @Value("${jwt.secret:ThisIsAVeryLongSecretKeyForHS256AlgorithmAtLeast256Bits}")
    private String secret;

    @Value("${jwt.expiration:86400000}") // 24 hours
    private Long expiration;

    @Value("${jwt.refresh.expiration:604800000}") // 7 days
    private Long refreshExpiration;

    // Für Token Revocation (einfache In-Memory Implementation)
    private final Set<String> revokedTokens = ConcurrentHashMap.newKeySet();

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // ============== TOKEN GENERATION ==============

    @Override
    public String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access_token");
        claims.put("face_auth", true);
        return createToken(claims, username, expiration);
    }

    @Override
    public String generateToken(String username, Map<String, Object> extraClaims) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access_token");
        claims.put("face_auth", true);
        if (extraClaims != null) {
            claims.putAll(extraClaims);
        }
        return createToken(claims, username, expiration);
    }

    @Override
    public String generateTokenWithRole(String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access_token");
        claims.put("face_auth", true);
        claims.put("roles", Arrays.asList(role));
        return createToken(claims, username, expiration);
    }

    @Override
    public String generateRefreshToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh_token");
        claims.put("token_id", UUID.randomUUID().toString());
        return createToken(claims, username, refreshExpiration);
    }

    // ============== TOKEN EXTRACTION ==============

    @Override
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    @Override
    public String extractEmail(String token) {
        Claims claims = extractAllClaims(token);
        // Email könnte im Subject oder als separater Claim sein
        String email = (String) claims.get("email");
        return email != null ? email : claims.getSubject();
    }

    @Override
    public String extractTokenId(String token) {
        Claims claims = extractAllClaims(token);
        return (String) claims.get("token_id");
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        Claims claims = extractAllClaims(token);
        Object rolesObj = claims.get("roles");

        if (rolesObj instanceof List) {
            return (List<String>) rolesObj;
        } else if (rolesObj instanceof String) {
            return Arrays.asList((String) rolesObj);
        }
        return new ArrayList<>();
    }

    @Override
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // ============== TOKEN VALIDATION ==============

    @Override
    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            final String username = extractUsername(token);
            return (username.equals(userDetails.getUsername())
                    && !isTokenExpired(token)
                    && !isTokenRevoked(token));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isTokenValid(String token) {
        try {
            return !isTokenExpired(token) && !isTokenRevoked(token);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    @Override
    public boolean isRefreshToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            String type = (String) claims.get("type");
            return "refresh_token".equals(type);
        } catch (Exception e) {
            return false;
        }
    }

    // ============== TOKEN MANAGEMENT ==============

    @Override
    public String refreshToken(String refreshToken) {
        if (!isRefreshToken(refreshToken) || isTokenExpired(refreshToken)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String username = extractUsername(refreshToken);
        return generateToken(username);
    }

    @Override
    public long getTokenRemainingTime(String token) {
        try {
            Date expiration = extractExpiration(token);
            long remainingMillis = expiration.getTime() - System.currentTimeMillis();
            return Math.max(0, remainingMillis / 1000); // Return in seconds
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void revokeToken(String token) {
        String tokenId = extractTokenId(token);
        if (tokenId != null) {
            revokedTokens.add(tokenId);
        } else {
            // Fallback: speichere einen Hash des Tokens
            revokedTokens.add(Integer.toString(token.hashCode()));
        }
    }

    @Override
    public boolean isTokenRevoked(String token) {
        String tokenId = extractTokenId(token);
        if (tokenId != null) {
            return revokedTokens.contains(tokenId);
        }
        // Fallback: prüfe Hash
        return revokedTokens.contains(Integer.toString(token.hashCode()));
    }

    // ============== PRIVATE HELPER METHODS ==============

    private String createToken(Map<String, Object> claims, String subject, Long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        // Füge token_id hinzu wenn nicht vorhanden
        claims.putIfAbsent("token_id", UUID.randomUUID().toString());

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .setIssuer("FaceAuth")
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    private Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }
}