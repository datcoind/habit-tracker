# Networking

Use this file when adding or changing API calls, DTOs, auth, retry, cache, or network error handling.

## Layer Rule

Networking belongs to Data. Domain and Presentation must not depend on Retrofit services, HTTP clients, JSON DTOs, Firebase response objects, or raw network exceptions.

```text
Presentation -> Domain repository interface <- Data repository implementation -> RemoteDataSource -> API service
```

## API Service

Keep API services small and endpoint-focused:

```kotlin
interface FeatureApi {
    suspend fun getFeature(id: String): FeatureResponse
}
```

Rules:

- API service returns DTOs.
- Remote data source handles API service calls.
- Repository maps DTOs to domain models.
- ViewModel never calls API service directly.

## DTOs

DTO rules:

- DTOs live in Data.
- DTO names end with `Request`, `Response`, or `Dto`.
- DTOs should mirror wire format.
- Do not expose DTOs to Domain or Presentation.
- Keep serialization annotations in DTO files.

## Error Model

Convert network errors before they reach UI:

```kotlin
sealed interface NetworkError {
    data object NoConnection : NetworkError
    data object Timeout : NetworkError
    data class Server(val code: Int) : NetworkError
    data object Unknown : NetworkError
}
```

Domain should receive app-level result types, not raw HTTP exceptions.

## Retry And Timeout

Rules:

- Set explicit connect, read, and write timeouts.
- Retry only idempotent calls by default.
- Use exponential backoff for retryable background work.
- Do not retry authentication failures endlessly.
- Do not retry user actions silently if it causes duplicate purchases, duplicate writes, or duplicate submissions.

## Authentication

Rules:

- Keep auth token storage behind a repository or data source.
- Do not log auth headers.
- Refresh tokens through a bounded flow.
- If refresh fails, clear session state through an explicit use case.
- Do not pass tokens through Fragment arguments or Intent extras.

## Caching

Choose caching by data type:

- Static config: remote config or local cache with refresh policy.
- User data: local database when offline support is required.
- Short-lived API response: memory cache only when it reduces repeated work.
- Images: use Glide or the existing image-loading approach.

Always define invalidation behavior.

## Connectivity

Use the existing `NetworkMonitor` or a project wrapper before adding another connectivity utility.

UI should represent:

- Loading.
- Offline/no connection.
- Retryable error.
- Non-retryable error.
- Empty success.

## Testing

Test:

- DTO-to-domain mapping.
- Success response.
- Empty response.
- Timeout/no connection.
- Server error.
- Auth refresh behavior.
- Cache hit and cache invalidation.

## Handoff Checklist

- DTOs stay in Data.
- Domain receives domain models and app-level results.
- ViewModel does not call network APIs.
- Sensitive headers are not logged.
- Timeout and retry behavior are explicit.
- Cache invalidation is documented.
