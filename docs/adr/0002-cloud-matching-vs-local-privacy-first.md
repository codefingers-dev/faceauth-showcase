# ADR-0002: Cloud-based face matching (AWS Rekognition) instead of local, privacy-first matching

- **Status:** Accepted
- **Date:** 2026-07-06
- **Deciders:** CodeFingers (project owner / lead engineer)
- **Related:** ADR-0001 (migration to Spring Authorization Server)

---

## Context

FaceAuth's original design goal was **privacy-first biometric authentication**: face
templates encrypted locally with a per-user, password-derived key (AES-256-GCM / PBKDF2),
matched on-device, so that no biometric data leaves the user's control and not even the
server can read a stored template ("zero-knowledge" storage).

Two problems surfaced when trying to make the login flow actually work on this local path:

1. **The local face recognition was never real.** The feature-extraction and
   (de)serialization in `FaceTemplateService` were placeholders — `deserializeFeatures`
   returned an empty vector (`new double[512]`), so any stored template compared against
   effectively nothing. Registration appeared to succeed, but a login could never match.

2. **The concept has a fundamental cryptographic tension.** "Templates encrypted with a
   user secret" and "log in with the face alone" are mutually exclusive: decrypting a
   per-user template requires the user's secret (password), so a pure face-only login is
   impossible without weakening the encryption. And matching *on encrypted data* (so the
   server never decrypts) requires specialised techniques — **fuzzy extractors** or
   **homomorphic encryption** — which are research-grade, lack production-ready libraries,
   and are far outside the scope of this project.

In short: the local, privacy-first path was an architectural vision with an unfinished and
genuinely hard core.

## Decision

Use **AWS Rekognition** for face matching:

- Registration calls `IndexFaces` to store the face in a Rekognition collection, keyed by
  the application's user id (`externalImageId`).
- Login calls `SearchFacesByImage`; Rekognition returns the matching user id directly.
  No password and no decryption key are required — the face both identifies and
  authenticates the user.

This is wired into the OAuth2 flow through the custom `FaceAuthenticationProvider`
(see ADR-0001).

## Consequences

### Positive

- **It works, end-to-end.** Real face recognition (high-confidence matching), integrated
  into a standards-compliant OAuth2 authorization-code flow.
- **Face-only login** becomes possible (Rekognition needs only the image), which was the
  original UX goal.
- Removes the dependency on unfinished, research-grade local biometric cryptography.

### Negative (the trade-off, stated plainly)

- **This is not privacy-first.** Biometric templates live in AWS Rekognition's cloud
  collection, and matching happens in the cloud — the opposite of the original
  zero-knowledge goal.
- **No real liveness / anti-spoofing.** A held-up or uploaded photo can currently
  authenticate; the quality check is not liveness detection.

The decision consciously chooses **a working, demonstrable system now** over an
incomplete privacy-first ideal. The privacy-first design is preserved as the long-term
**vision**, not discarded — the `RekognitionService` interface (with `AwsRekognitionService`
and `MockRekognitionService` implementations) is the extension point through which a real
local-embedding implementation could later be added without touching the OAuth layer.

## Roadmap (how the two paths reconcile)

- **Next step — React frontend + AWS Face Liveness.** Real anti-spoofing requires live
  video interaction via the AWS Amplify Face Liveness SDK, which runs in a JavaScript
  frontend. So a React frontend is the prerequisite, and live-ness detection is layered
  on top of it. This closes the photo-spoofing gap while staying on the cloud path.
- **Long-term vision — local privacy-first matching.** A future
  `LocalEmbeddingRekognitionService` could produce real, comparable feature vectors
  locally, encrypt them, and match by similarity — realising the original zero-knowledge
  goal. This remains an open, hard problem and is explicitly out of current scope.

## Considered alternatives

- **Finish the local encrypted-matching path now.** Rejected: requires real local
  embeddings plus fuzzy-extractor / homomorphic techniques — research-grade effort,
  disproportionate to the project's goal and timeline.
- **A hosted IdP (Auth0 / Okta / Cognito).** Rejected in ADR-0001's spirit: removes the
  ability to integrate a custom biometric authentication step, which is the whole point.
