package com.codefingers.FaceAuth;

import com.codefingers.FaceAuth.service.RekognitionService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the OAuth2 Authorization Code flow (with PKCE) exposed
 * by Spring Authorization Server.
 *
 * Runs against a real PostgreSQL instance in a Testcontainers-managed container
 * — the same engine used in production — so the JDBC client/authorization store
 * and the Flyway migrations are exercised exactly as they run for real. Spring
 * Boot's @ServiceConnection wires the container's JDBC details into the context,
 * overriding application.properties; Flyway then applies V1/V2 to the fresh
 * database on startup. AWS Rekognition is mocked; the biometric login step is
 * out of scope here (an authenticated principal is supplied directly).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OAuth2FlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private static final String CLIENT_ID = "faceauth-demo-client";
    private static final String CLIENT_SECRET = "secret";
    private static final String REDIRECT_URI =
            "http://127.0.0.1:8080/login/oauth2/code/faceauth-demo-client";

    // RFC 7636 example PKCE pair — verifier hashes (S256) to the challenge below.
    private static final String CODE_VERIFIER =
            "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CODE_CHALLENGE =
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";

    @Autowired
    private MockMvc mockMvc;

    // Keeps FaceAuthenticationProvider wireable without instantiating the real
    // AWS-backed service. These OAuth2 tests never call it.
    @MockBean
    private RekognitionService rekognitionService;

    // -- Happy path: authorize -> code -> access + refresh token -------------
    @Test
    void authorizationCodeFlow_issuesAccessAndRefreshToken() throws Exception {
        String code = obtainAuthorizationCode();

        mockMvc.perform(post("/oauth2/token")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(CLIENT_ID, CLIENT_SECRET))
                        .param("grant_type", "authorization_code")
                        .param("code", code)
                        .param("redirect_uri", REDIRECT_URI)
                        .param("code_verifier", CODE_VERIFIER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").exists())
                .andExpect(jsonPath("$.refresh_token").exists())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.scope").value("openid"));
    }

    // -- Refresh: exchange refresh_token for a fresh access token -------------
    @Test
    void refreshTokenFlow_issuesNewAccessToken() throws Exception {
        String code = obtainAuthorizationCode();

        MvcResult tokenResult = mockMvc.perform(post("/oauth2/token")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(CLIENT_ID, CLIENT_SECRET))
                        .param("grant_type", "authorization_code")
                        .param("code", code)
                        .param("redirect_uri", REDIRECT_URI)
                        .param("code_verifier", CODE_VERIFIER))
                .andExpect(status().isOk())
                .andReturn();

        String refreshToken = JsonPath.read(
                tokenResult.getResponse().getContentAsString(), "$.refresh_token");

        mockMvc.perform(post("/oauth2/token")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(CLIENT_ID, CLIENT_SECRET))
                        .param("grant_type", "refresh_token")
                        .param("refresh_token", refreshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").exists());
    }

    // -- Negative: a bogus authorization code is rejected --------------------
    @Test
    void tokenRequest_withInvalidCode_isRejected() throws Exception {
        mockMvc.perform(post("/oauth2/token")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(CLIENT_ID, CLIENT_SECRET))
                        .param("grant_type", "authorization_code")
                        .param("code", "this-code-was-never-issued")
                        .param("redirect_uri", REDIRECT_URI)
                        .param("code_verifier", CODE_VERIFIER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    // -- Negative: a real code with the wrong PKCE verifier is rejected ------
    @Test
    void tokenRequest_withWrongPkceVerifier_isRejected() throws Exception {
        String code = obtainAuthorizationCode();

        mockMvc.perform(post("/oauth2/token")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(CLIENT_ID, CLIENT_SECRET))
                        .param("grant_type", "authorization_code")
                        .param("code", code)
                        .param("redirect_uri", REDIRECT_URI)
                        .param("code_verifier", "the-wrong-verifier-value-000000000000000000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    // -- Helpers -------------------------------------------------------------

    /**
     * Drives GET /oauth2/authorize as an authenticated user and extracts the
     * authorization code from the redirect Location. Consent is disabled on the
     * demo client, so this returns the code directly.
     */
    private String obtainAuthorizationCode() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorize")
                        .queryParam("response_type", "code")
                        .queryParam("client_id", CLIENT_ID)
                        .queryParam("redirect_uri", REDIRECT_URI)
                        .queryParam("scope", "openid")
                        .queryParam("code_challenge", CODE_CHALLENGE)
                        .queryParam("code_challenge_method", "S256")
                        .with(user("b7632a23-0bcc-46d9-8865-99fbbb7d2914").roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String location = result.getResponse().getRedirectedUrl();
        assertThat(location).as("authorize redirect location").isNotNull();

        MultiValueMap<String, String> params =
                UriComponentsBuilder.fromUriString(location).build().getQueryParams();
        String code = params.getFirst("code");
        assertThat(code).as("authorization code in redirect").isNotBlank();
        return code;
    }

    private static String basicAuth(String clientId, String clientSecret) {
        String creds = clientId + ":" + clientSecret;
        String encoded = Base64.getEncoder()
                .encodeToString(creds.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
}