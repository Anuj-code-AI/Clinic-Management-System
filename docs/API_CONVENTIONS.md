# API Conventions

- Use `ApiResponse<T>` for success/error payloads; HTTP 204 has no body.
- Preserve correct HTTP status codes.
- Validate request DTOs with Jakarta Bean Validation and `@Valid`.
- Never expose JPA entities directly.
- Controllers delegate business rules to services and do not call repositories.
- Use `/api/v1` versioning.
- Paginate collection endpoints and enforce maximum page size.
- Do not expose stack traces, SQL errors, secrets, passwords, OTPs, cookies, JWTs or refresh tokens.
- Do not log request bodies indiscriminately.
- Use stable error codes and generic authentication failure messages.
- Public endpoints must be narrowly allow-listed; all other protected endpoints require authentication and authorization.
- Document request/response contracts and role access for each endpoint.
