package com.codefingers.FaceAuth.config;

import com.codefingers.FaceAuth.security.FaceAuthenticationFilter;
import com.codefingers.FaceAuth.security.FaceAuthenticationProvider;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Security configuration built on Spring Authorization Server.
 *
 * Chain 1 handles the OAuth2/OIDC authorization-server endpoints.
 * Chain 2 handles everything else, including the custom face login:
 *   POST /login is processed by FaceAuthenticationFilter -> FaceAuthenticationProvider.
 *
 * Face auth replaces the password login step; the OAuth flow itself is unchanged.
 * See ADR-0001.
 */
@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ── Chain 1: OAuth2 Authorization Server endpoints ──────────────
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);

        http.getConfigurer(OAuth2AuthorizationServerConfigurer.class)
                .oidc(Customizer.withDefaults());          // enable OpenID Connect 1.0

        http
                .exceptionHandling(ex -> ex
                        // Unauthenticated users are sent to our face login page
                        .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login.html")))
                .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));

        log.info("Configured OAuth2 Authorization Server security filter chain");
        return http.build();
    }

    // ── Chain 2: app pages, H2 console, and the custom face login ───
    @Bean
    @Order(2)
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http,
                                                          FaceAuthenticationProvider faceAuthenticationProvider) throws Exception {

        // Authentication manager backed by our face auth provider
        AuthenticationManager authenticationManager = new ProviderManager(faceAuthenticationProvider);

        // Face login filter: intercepts POST /login
        FaceAuthenticationFilter faceFilter = new FaceAuthenticationFilter(authenticationManager);
        // Persist the authenticated context to the HTTP session so the OAuth
        // authorize request (chain 1) sees the login on the redirect back.
        faceFilter.setSecurityContextRepository(new HttpSessionSecurityContextRepository());
        // On success, resume the saved OAuth authorize request
        faceFilter.setAuthenticationSuccessHandler(new SavedRequestAwareAuthenticationSuccessHandler());
        // On failure, back to the login page with ?error
        faceFilter.setAuthenticationFailureHandler(new SimpleUrlAuthenticationFailureHandler("/login.html?error"));

        http
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers(PathRequest.toH2Console()).permitAll()
                        // Everything else stays open for now (face API, static frontend, login page).
                        // The protected resource is the OAuth flow itself, enforced in chain 1.
                        .anyRequest().permitAll())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())                                  // dev only
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authenticationManager(authenticationManager)
                .addFilterBefore(faceFilter, UsernamePasswordAuthenticationFilter.class);

        log.info("Configured default security filter chain with face login");
        return http.build();
    }

    // ── Registered client: JDBC-backed (H2) ────────────────────────
    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcRegisteredClientRepository(jdbcTemplate);
    }

    // ── Seed the demo client once, if not already in the DB ─────────
    @Bean
    public CommandLineRunner seedDemoClient(RegisteredClientRepository repository,
                                            PasswordEncoder passwordEncoder) {
        return args -> {
            if (repository.findByClientId("faceauth-demo-client") == null) {
                RegisteredClient demoClient = RegisteredClient.withId(UUID.randomUUID().toString())
                        .clientId("faceauth-demo-client")
                        .clientName("FaceAuth Demo")
                        .clientSecret(passwordEncoder.encode("secret"))
                        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                        .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                        .redirectUri("http://127.0.0.1:8080/login/oauth2/code/faceauth-demo-client")
                        .postLogoutRedirectUri("http://127.0.0.1:8080/")
                        .scope(OidcScopes.OPENID)
                        .scope(OidcScopes.PROFILE)
                        .clientSettings(ClientSettings.builder()
                                // Relaxed for the first end-to-end smoke test.
                                // Re-enabled in the next step (consent page + PKCE test).
                                .requireAuthorizationConsent(false)
                                .requireProofKey(true)
                                .build())
                        .build();
                repository.save(demoClient);
                log.info("Seeded demo client: faceauth-demo-client");
            }
        };
    }

    // ── JDBC-backed authorization service ───────────────────────────
    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate,
                                                           RegisteredClientRepository repository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, repository);
    }

    // ── JWK source (RSA) for signing tokens + matching decoder ──────
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKey();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build();
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    private static KeyPair generateRsaKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate RSA key pair", ex);
        }
    }

    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder().build();
    }

    // ── Shared beans ────────────────────────────────────────────────
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}