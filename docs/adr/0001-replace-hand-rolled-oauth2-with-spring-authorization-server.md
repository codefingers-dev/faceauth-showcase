# ADR-0001: Replace the hand-rolled OAuth2 server with Spring Authorization Server

- **Status:** Accepted
- **Date:** 2026-03-17
- **Deciders:** CodeFingers (project owner / lead engineer)
- **Supersedes:** —
- **Baseline reference:** git tag `v0.9-handrolled-oauth2` (last commit before migration)

---

## Context

FaceAuth is a privacy-first authentication platform. Its distinctive feature is
**biometric face authentication** (AWS Rekognition, local-processing / privacy-by-design)
exposed through a standard OAuth2 authorization flow, so that third-party applications
can authenticate users via their face without those applications ever handling
biometric data.

In the initial MVP, the OAuth2 protocol layer was **built by hand**:

- Custom controllers for `/oauth2/authorize`, `/oauth2/token`, `/oauth2/revoke`
- Custom JPA entities: `OAuth2Client`, `OAuth2AuthorizationCode`, `OAuth2AccessToken`,
  `OAuth2RefreshToken`, `OAuth2Scope`, `OAuth2UserConsent`
- Custom JWT/RSA token generation and the associated services and repositories

This was a deliberate learning decision: implementing the protocol from scratch forced
a deep understanding of the grant types, the authorization-code and token flows, and
the protocol's attack surface. It served its purpose.

However, a hand-rolled OAuth2/OIDC implementation is **not an appropriate production
foundation**, and — for a project whose entire value proposition is security — it is
actively counterproductive. OAuth2/OIDC has many subtle, easy-to-miss attack surfaces
that a specialist team hardens over years:

- **PKCE** (Proof Key for Code Exchange) — mandatory for modern OAuth; protects the
  authorization-code flow against intercepted-code attacks.
- **State / Nonce validation** — CSRF protection on the login flow (state) and
  replay protection on the ID token (nonce).
- **Refresh-token rotation** — invalidating a refresh token after use and detecting
  reuse of a stolen token.
- **Timing-safe comparisons** — constant-time comparison of secrets/tokens to prevent
  timing attacks.
- **Leak-free, RFC-compliant error responses** — standardized error codes
  (`invalid_grant`, `invalid_client`) that do not reveal which part of a request was wrong.

A hand-written implementation will almost certainly get at least one of these wrong —
not through lack of skill, but because correctness here is the product of years of
specialist review. The industry rule *"don't roll your own crypto"* applies equally to
authentication protocols.

There is also a credibility dimension: an experienced reviewer who sees a hand-rolled
OAuth server on a *security* project is more likely to read it as *"doesn't know you
shouldn't do this"* than as *"impressive"* — the opposite of the intended signal.

## Decision

Migrate the OAuth2 protocol layer to **Spring Authorization Server (SAS)** — the official,
audited Spring project (successor to the deprecated Spring Security OAuth) that ships
hardened, RFC-compliant implementations of exactly these endpoints and flows.

Concretely:

- **Remove** the hand-rolled OAuth protocol layer: custom OAuth controllers, custom
  token generation, the six OAuth entities and their services/repositories.
- **Replace** those with SAS components: `RegisteredClient` /
  `RegisteredClientRepository`, `OAuth2AuthorizationService`, and SAS's built-in
  endpoints and token issuance.
- **Retain** the biometric layer (AWS Rekognition, face-matching, liveness, the
  AES-256-GCM / PBKDF2 encryption infrastructure), user management, persistence,
  infrastructure, and CI/CD — these are unchanged.
- **Integrate** face authentication as a **custom `AuthenticationProvider`** inside SAS.
  This is the designed extension point: face verification replaces the credential
  (password) step, while the standard OAuth flows sit unchanged on top. This
  integration is the project's actual innovation and the most technically substantial
  part of the system.

Persistence choice: use SAS's **JDBC** persistence
(`JdbcRegisteredClientRepository`, `JdbcOAuth2AuthorizationService`) for the OAuth
artifacts to maximize the use of standard, audited components; keep **JPA** for
`User` and the biometric domain. Mixing the two is normal and intentional.

## Consequences

### Positive

- The OAuth protocol runs on an audited, RFC-compliant, actively maintained foundation.
- PKCE, state/nonce, token rotation, timing-safe comparison, and leak-free error
  responses are handled correctly by the framework rather than by hand.
- The **biometric integration** — the genuinely original part — moves to the center of
  the project instead of being buried under protocol boilerplate.
- Net codebase shrinks while quality and signal density increase.
- Provides a strong, honest engineering narrative (see below).

### Negative / costs

- Non-trivial migration effort; the old OAuth entities and their data model are dropped.
- Mid-migration the project temporarily feels "torn apart" — mitigated by the tagged
  baseline (`v0.9-handrolled-oauth2`), which remains permanently retrievable.
- Requires learning SAS's configuration model (two filter chains, `RegisteredClient`,
  the `AuthenticationProvider` extension point).

### Follow-up work (tracked separately)

1. Flyway migrations for the stabilized SAS schema (clients, authorizations, consent).
2. Testcontainers-based flow tests against real PostgreSQL: authorization-code flow,
   refresh, revoke, expired token, invalid token.
3. Actuator health/readiness endpoints (also the bridge toward Kubernetes).
4. Roadmap (not required for this milestone): brute-force / rate limiting
   (Bucket4j or Resilience4j), real audit logging, secrets management with
   RSA signing-key rotation.

## Considered alternatives

- **Keep the hand-rolled server and harden it manually.** Rejected: reproducing what a
  specialist team maintains is not realistic, carries permanent security risk, and sends
  the wrong signal on a security project.
- **Use a hosted IdP (Auth0 / Okta / AWS Cognito).** Rejected for this project: it would
  remove the ability to integrate a *custom biometric grant*, which is the whole point.
  It also conflicts with the privacy-first / DSGVO-native, no-third-party-data positioning.
- **Keycloak.** A reasonable self-hosted option, but heavyweight for this scope and
  harder to extend with a custom biometric authentication step than SAS's native
  extension point. SAS keeps the system as a focused Spring application.

## Engineering narrative (rationale for keeping the history)

The hand-rolled implementation is preserved via tag `v0.9-handrolled-oauth2` and is not
discarded value — it is evidence of protocol-level understanding. The intended story:

> "OAuth2 was first implemented from scratch to genuinely understand the protocol —
> every grant type, the token flows, the attack surface. It was then deliberately
> migrated to Spring Authorization Server, because production auth protocols should not
> be hand-built. Face authentication is retained as a custom `AuthenticationProvider`."

This demonstrates both **depth** (the protocol was understood well enough to build it)
and **judgment** (knowing when to stop building and adopt a hardened standard) — the
combination that distinguishes a mid-level engineer from a junior one.
