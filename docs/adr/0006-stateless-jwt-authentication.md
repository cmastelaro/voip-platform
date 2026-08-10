# 6. Stateless JWT authentication for the control plane API

Date: 2026-08-07

## Status

Accepted

## Context

The provisioning API creates SIP credentials. Before this decision it had no
authentication: any client able to reach port 8080 could create or delete
extensions. Once the API became reachable across the LAN rather than only via
loopback, that stopped being theoretical.

The admin portal will need a login regardless, so the mechanism had to suit a
browser single-page application as well as direct API access.

Options considered:

1. **Session cookies.** Server-side session state, natural for server-rendered
   applications. Requires session storage and CSRF protection, and fits a SPA
   plus native mobile client poorly.
2. **HTTP Basic.** Trivial to implement, but sends credentials on every request
   and offers no expiry or claims.
3. **Stateless JWT bearer tokens.**

## Decision

JWT bearer tokens, signed HS256, validated by Spring Security's OAuth2 Resource
Server rather than a hand-written filter.

- **Validation is framework-provided.** `oauth2ResourceServer(...jwt())` performs
  signature verification, expiry checking and claim extraction. Custom JWT
  filters are a common tutorial pattern and a common source of subtle
  authentication bugs.
- **HS256 (shared secret), not RS256.** A single service both issues and
  validates tokens, so asymmetric keys add key distribution complexity for no
  benefit. RS256 becomes correct if a separate service ever needs to validate
  without being able to issue.
- **CSRF protection disabled deliberately.** CSRF exploits credentials the
  browser attaches automatically — cookies. A bearer token is attached by
  application code, so the attack does not apply. This is a consequence of the
  token choice, not an oversight.
- **Sessions disabled** (`STATELESS`). No server-side session state exists.
- **Admin credentials from configuration**, as a bcrypt hash. Plain passwords
  never appear in configuration or source.
- **Login responses are deliberately vague.** A failed login does not indicate
  whether the username or the password was wrong, to avoid username enumeration.

## Consequences

**Positive**

- No session store, and horizontal scaling requires no shared state.
- The same mechanism serves the React portal and the Android client.
- Claims travel with the request, so authorisation decisions need no lookup.

**Negative**

- **Tokens cannot be revoked.** A stolen token is valid until it expires. TTL is
  therefore short (60 minutes, configurable). Genuine revocation would require a
  denylist, which reintroduces the server-side state this design avoids.
- **JWT payloads are encoded, not encrypted.** Anyone holding a token can read
  its claims; the signature prevents modification, not inspection. No secret may
  be placed in a token.
- Refresh tokens are not implemented. Sessions end at expiry and the user logs in
  again. Acceptable for an admin portal; a mobile client would want refresh.
- A single hardcoded admin user does not scale. Database-backed users with roles
  are the natural next step, and the token already carries a `scope` claim in
  anticipation.
