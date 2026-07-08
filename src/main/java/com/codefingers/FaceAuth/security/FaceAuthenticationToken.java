package com.codefingers.FaceAuth.security;


import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

/**
 * Authentication token carrying the three factors for a face login:
 * email (identifies the user + derives the decryption key),
 * password (second half of the key derivation),
 * and the face image bytes (biometric verification).
 *
 * Before authentication: principal = email, credentials/image populated.
 * After authentication: principal = userId, credentials/image cleared.
 */
public class FaceAuthenticationToken extends AbstractAuthenticationToken {

    private final Object principal;   // email (pre-auth) or userId (post-auth)
    private String password;          // cleared after authentication
    private byte[] faceImage;         // cleared after authentication

    // Pre-authentication constructor
    public FaceAuthenticationToken(String email, String password, byte[] faceImage) {
        super(null);
        this.principal = email;
        this.password = password;
        this.faceImage = faceImage;
        setAuthenticated(false);
    }

    // Post-authentication constructor
    public FaceAuthenticationToken(Object principal, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.principal = principal;
        this.password = null;
        this.faceImage = null;
        super.setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return this.password;
    }

    @Override
    public Object getPrincipal() {
        return this.principal;
    }

    public byte[] getFaceImage() {
        return this.faceImage;
    }

    @Override
    public void eraseCredentials() {
        super.eraseCredentials();
        this.password = null;
        this.faceImage = null;
    }
}