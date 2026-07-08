package com.codefingers.FaceAuth.security;

// NOTE: adjust these three imports to your actual packages if they differ
// (the IDE will offer the fix). RekognitionService came from logs as
// com.codefingers.FaceAuth.service; User/UserRepository packages are a guess.
import com.codefingers.FaceAuth.entity.User;
import com.codefingers.FaceAuth.repository.UserRepository;
import com.codefingers.FaceAuth.service.RekognitionService;
import org.springframework.security.core.GrantedAuthority;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;


import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FaceAuthenticationProvider}: the security decision at
 * the heart of FaceAuth. These are deliberately pure unit tests (no Spring
 * context, AWS mocked) so each authentication path is asserted in isolation —
 * complementing the OAuth2 integration test that proves the flow as a whole.
 *
 * The provider builds its authenticated token from userId only (no credentials
 * retained), so the tests assert the principal and authorities, not a password.
 */
@ExtendWith(MockitoExtension.class)
class FaceAuthenticationProviderTest {

    private static final String USER_ID = "b7632a23-0bcc-46d9-8865-99fbbb7d2914";
    private static final byte[] FACE = new byte[]{1, 2, 3, 4};

    @Mock
    private UserRepository userRepository;

    @Mock
    private RekognitionService rekognitionService;

    @InjectMocks
    private FaceAuthenticationProvider provider;

    /** The same shape the filter builds: email/password null, image carried. */
    private FaceAuthenticationToken tokenWith(byte[] faceImage) {
        return new FaceAuthenticationToken(null, null, faceImage);
    }

    // ── Happy path ──────────────────────────────────────────────────────────
    @Test
    void authenticatesMatchingFace_returnsAuthenticatedToken() {
        when(rekognitionService.checkLiveness(FACE)).thenReturn(true);
        when(rekognitionService.searchFace(FACE)).thenReturn(USER_ID);
        User user = mock(User.class);
        when(user.getId()).thenReturn(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        Authentication result = provider.authenticate(tokenWith(FACE));

        assertThat(result.isAuthenticated()).isTrue();
        assertThat(result.getPrincipal()).isEqualTo(USER_ID);
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER");
    }

    // ── Anti-spoofing gate short-circuits before any face search ────────────
    @Test
    void rejectsWhenLivenessFails_andNeverSearches() {
        when(rekognitionService.checkLiveness(FACE)).thenReturn(false);

        assertThatThrownBy(() -> provider.authenticate(tokenWith(FACE)))
                .isInstanceOf(BadCredentialsException.class);

        verify(rekognitionService, never()).searchFace(any());
        verifyNoInteractions(userRepository);
    }

    // ── No face in the collection ───────────────────────────────────────────
    @Test
    void rejectsWhenNoFaceMatch_andNeverLoadsUser() {
        when(rekognitionService.checkLiveness(FACE)).thenReturn(true);
        when(rekognitionService.searchFace(FACE)).thenReturn(null);

        assertThatThrownBy(() -> provider.authenticate(tokenWith(FACE)))
                .isInstanceOf(BadCredentialsException.class);

        verify(userRepository, never()).findById(any());
    }

    // ── Rekognition matched an id with no local user record ─────────────────
    @Test
    void rejectsWhenMatchedUserHasNoRecord() {
        when(rekognitionService.checkLiveness(FACE)).thenReturn(true);
        when(rekognitionService.searchFace(FACE)).thenReturn(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> provider.authenticate(tokenWith(FACE)))
                .isInstanceOf(BadCredentialsException.class);
    }

    // ── Empty image is rejected before any AWS call ─────────────────────────
    @Test
    void rejectsEmptyFaceImage_withoutTouchingRekognition() {
        assertThatThrownBy(() -> provider.authenticate(tokenWith(new byte[0])))
                .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(rekognitionService, userRepository);
    }

    // ── supports() contract ─────────────────────────────────────────────────
    @Test
    void supports_onlyFaceAuthenticationToken() {
        assertThat(provider.supports(FaceAuthenticationToken.class)).isTrue();
        assertThat(provider.supports(UsernamePasswordAuthenticationToken.class)).isFalse();
    }
}