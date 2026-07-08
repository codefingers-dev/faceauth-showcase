![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.1.5](https://img.shields.io/badge/Spring%20Boot-3.1.5-brightgreen)
![Tests](https://img.shields.io/badge/tests-4%20integration%20%2B%206%20unit-informational)

# FaceAuth — Biometric OAuth2 Authorization Server

A standards-compliant OAuth2 / OpenID Connect authorization server that uses
**face recognition as the login step**, built on **Spring Authorization Server**
with **AWS Rekognition** for biometric matching.

Third-party applications can authenticate users through a normal OAuth2
Authorization Code flow — but instead of a password, the user proves their
identity with their face.

> **Status:** working end-to-end (face login → authorization code), covered by
> 10 tests (4 OAuth2 integration + 6 provider unit), all green. Portfolio /
> learning project. See [Known Limitations](#known-limitations--roadmap) for an
> honest account of what is and isn't production-ready.

---

## What it does

- Exposes the standard OAuth2/OIDC endpoints (`/oauth2/authorize`, `/oauth2/token`,
  `/oauth2/jwks`, `/.well-known/openid-configuration`, …) via Spring Authorization Server.
- Replaces the password login step with **biometric face authentication**: the user
  uploads/captures a face image, AWS Rekognition identifies them, and the OAuth2 flow
  continues unchanged.
- Issues RS256-signed JWT access tokens and enforces **PKCE** on the authorization-code flow.

## ✅ Verified end-to-end

The full **face-only** OAuth2 Authorization Code flow (with PKCE) runs end-to-end:
a client sends an authorize request, the user proves their identity with their
face, and the server issues an authorization code.

**Authorization code, issued after a successful face match:**

![Authorization code in the redirect URL](docs/images/authorization-code.png)

<sub>The "connection refused" page is expected — nothing runs on
`127.0.0.1:8080`. The `?code=…` in the address bar is the proof the server
issued the authorization code and redirected back to the client's callback.</sub>

**Server log of a successful login** — the liveness gate passes, AWS Rekognition
returns a high-confidence match, and the authenticated security context is set
(this is the real flow, not a mock):

```text
AwsRekognitionService     : Liveness check: Eyes open=true, Quality=true, Not occluded=true, Result=true
AwsRekognitionService     : Face matched with 100.0% confidence for user: b7632a23-…
FaceAuthenticationProvider: Face login succeeded for user b7632a23-…
FaceAuthenticationFilter  : Set SecurityContextHolder to FaceAuthenticationToken
                            [Principal=b7632a23-…, Authenticated=true, Granted Authorities=[ROLE_USER]]
```

## Why it's interesting (the engineering story)

The OAuth2 protocol layer was **first hand-built from scratch** — custom controllers,
custom token generation, custom entities — to genuinely understand the protocol: the
grant types, the token flows, and the attack surface.

It was then **deliberately migrated to Spring Authorization Server**, the official,
audited Spring project. Rolling your own OAuth server is an anti-pattern: PKCE,
state/nonce, refresh-token rotation, timing-safe comparisons and leak-free error
responses are exactly the details a hand-written implementation gets wrong. The
biometric layer — the actual innovation — was kept and re-integrated as a custom
`AuthenticationProvider`.

That decision is documented in
[`docs/adr/0001-replace-hand-rolled-oauth2-with-spring-authorization-server.md`](docs/adr).
The hand-rolled version is preserved under git tag `v0.9-handrolled-oauth2`.

This demonstrates both **depth** (the protocol was understood well enough to build it)
and **judgment** (knowing when to stop building and adopt a hardened standard).

## Architecture

```
  Client app                    FaceAuth (this project)                 AWS
 ┌──────────┐   /oauth2/authorize   ┌───────────────────────────┐
 │  3rd-party│ ────────────────────▶ │ Spring Authorization Server│
 │    app    │                       │  (OAuth2 / OIDC endpoints) │
 └──────────┘ ◀──── auth code ────── └────────────┬──────────────┘
                                                   │ not logged in →
                                                   ▼
                                     ┌───────────────────────────┐
                                     │  Face login page          │
                                     │  (image upload)           │
                                     └────────────┬──────────────┘
                                                   │ image bytes
                                                   ▼
                                     ┌───────────────────────────┐   searchFace   ┌──────────────┐
                                     │ FaceAuthenticationProvider │ ─────────────▶ │ AWS          │
                                     │ (custom AuthenticationProvider)             │ Rekognition  │
                                     └────────────┬──────────────┘ ◀── userId ──── └──────────────┘
                                                   │ authenticated
                                                   ▼
                                     resume OAuth2 flow → issue authorization code
```

- **Two Spring Security filter chains**: one for the authorization-server endpoints,
  one for the app pages and the custom face login.
- **`FaceAuthenticationProvider`**: the custom extension point where face recognition
  replaces the password check.
- **JDBC persistence** for registered clients and authorizations (PostgreSQL, schema
  managed by Flyway).

## Tech stack

| Area | Choice |
|------|--------|
| Language / runtime | Java 17 |
| Framework | Spring Boot 3.1.5, Spring Security |
| OAuth2 | Spring Authorization Server 1.1.x (PKCE enabled) |
| Biometrics | AWS Rekognition (`IndexFaces` / `SearchFacesByImage`) |
| Persistence | PostgreSQL + Flyway (versioned migrations) |
| Testing | JUnit 5, Mockito, Testcontainers |
| Build | Maven |

## Getting started

**Prerequisites:** Java 17, Maven, Docker (for PostgreSQL / Testcontainers), and an
AWS account with Rekognition permissions (`DetectFaces`, `IndexFaces`,
`SearchFacesByImage`, `CreateCollection`, `DeleteFaces`).

> **Note:** running the app requires **your own AWS Rekognition credentials** — the
> biometric matching happens in AWS. Credentials are read from the default AWS
> credential chain (environment variables, `~/.aws/credentials`, or an IAM role) and
> are never committed to this repository.

1. **Start PostgreSQL** (e.g. via Docker):

   ```bash
   docker run --name faceauth-postgres -e POSTGRES_DB=faceauth \
     -e POSTGRES_USER=faceauth -e POSTGRES_PASSWORD=faceauth \
     -p 5432:5432 -d postgres:16
   ```

2. **Provide AWS credentials** via environment variables (or `~/.aws/credentials`):

   ```bash
   export AWS_ACCESS_KEY_ID=your_key
   export AWS_SECRET_ACCESS_KEY=your_secret
   export AWS_REGION=eu-central-1
   ```

3. **Run:**

   ```bash
   mvn clean spring-boot:run
   ```

   Flyway applies the schema migrations on startup.

4. **Verify the authorization server** is up:

   ```
   http://localhost:8081/.well-known/openid-configuration
   ```

5. **Register a face** via the demo page at `http://localhost:8081/register.html`
   (enter an email and provide a clear frontal photo). Oversized images are downscaled
   automatically to fit Rekognition's 5 MB limit.

6. **Try the face login flow** by starting an authorization request; you'll be sent to
   the face login page (`login.html`), and after a successful face match the server
   redirects back with an authorization `code`.

## Testing

Two layers, deliberately separated — fast unit tests for logic, a slower
integration test for the protocol as a whole:

- **Integration — `OAuth2FlowIntegrationTest`** drives the OAuth2 protocol against a
  real **PostgreSQL** instance in a Testcontainers-managed container (the same engine
  used in production; Flyway applies the migrations to the fresh database). AWS
  Rekognition is mocked and the login step is supplied by an authenticated principal:
  authorize → token (access + refresh), the refresh-token grant, and two negative cases
  (invalid authorization code, wrong PKCE verifier → `invalid_grant`).
- **Unit — `FaceAuthenticationProviderTest`** asserts the biometric authentication
  decision in isolation (pure Mockito, no Spring context): the liveness-failure
  short-circuit, no face match, a match with no local user record, an empty image,
  and the `supports()` contract.

```bash
mvn test
```

![All tests green](docs/images/tests-green.png)

## Known limitations & roadmap

This is a portfolio project. The limitations below are **known and intentional** — being
explicit about them is part of the point.

- **No real liveness / anti-spoofing.** The current "liveness" check only validates image
  quality (eyes open, brightness, sharpness). It does **not** distinguish a live person
  from a held-up photo — so a photo of the user can currently authenticate. Real
  anti-spoofing requires live video interaction (**AWS Face Liveness** via the Amplify
  frontend SDK), which is on the roadmap and depends on a React frontend.
- **Cloud-based matching (not privacy-first).** Face templates live in AWS Rekognition's
  collection, and matching happens in the cloud. The original design goal was a
  privacy-first, locally-encrypted approach; that trade-off (convenience/working demo vs.
  zero-knowledge) is documented in ADR-0002. The local variant remains the architectural
  vision behind the `RekognitionService` interface.
- **Consent screen disabled** for the demo (first-party client only).
- **Full PKCE flow** is configured and enforced (`require-proof-key=true`), but the
  end-to-end PKCE test needs a real OAuth client (e.g. the planned frontend).
- **Dev secrets:** the RSA signing key is generated at startup; production would use a
  managed/rotated key.

**Roadmap:** React frontend · AWS Face Liveness · rate limiting · audit logging ·
Actuator health/readiness.

## Architecture decisions

Key decisions are recorded as ADRs in [`docs/adr/`](docs/adr):

- **ADR-0001** — Replace the hand-rolled OAuth2 server with Spring Authorization Server.
- **ADR-0002** — Cloud matching vs. local privacy-first (convenience vs. zero-knowledge).

## ⚠️ Intellectual Property Notice

© 2026 CodeFingers. All rights reserved.
This repository is a portfolio showcase demonstrating architecture and engineering
practices. Not licensed for commercial use or redistribution.

## License

For portfolio / demonstration purposes.