# Security Verification (Phase 1)

## Request Contract

- Public endpoints: POST login, register, refresh; GET article list, article detail, and comments.
- Authenticated endpoints use the Authorization header (legacy raw token or Bearer token).
- Personal article queries no longer accept a URL token as the user identity.
- Authors may edit or delete their own articles and add their own content blocks. Administrators may operate on others' articles.
- Batch deletion checks every article and rejects empty, duplicate, or invalid IDs.
- Monitoring and cache administration require ROLE_ADMIN.
- Publication, comments, likes, and profile changes derive identity from the authenticated principal.
- Public registration always creates a normal user, regardless of submitted role or ID.
- Authentication failures return HTTP 401; authorization failures return HTTP 403. A database failure during authentication returns HTTP 503.

## Isolated Regression Tests

Run from the backend repository root:

```powershell
mvn -pl web -am "-Dtest=SecurityBoundaryTests,TokenAndRegistrationTests" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

These tests mock persistence and external services. They do not prove MySQL, Redis, MongoDB, MinIO, or AI integrations work.
Do not run the entire existing backend test suite against production data: some older tests mutate database records.

Run from the frontend repository root:

```powershell
npm run test:unit -- --run
npm run build
```

## Runtime Caveats And Next Phase

- Application startup alone does not prove database connectivity when the database startup validator is disabled.
- Check the process working directory when loading .env. A relative import may miss the backend root .env when launched from web.
- For Maven spring-boot:run, install updated common/model modules first, or use a reactor-built packaged application, to avoid stale local dependency JARs.
- Remaining work includes database startup configuration, refresh-token rotation/revocation, Redis TTLs, cache invalidation, input validation, error-message sanitization, and full business integration tests.
- WebSocket handshake remains public for compatibility; channel-level authentication is not covered by this phase.
