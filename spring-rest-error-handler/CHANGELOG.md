# Changelog

## [0.1.0] - 2024-07-18
### Added
- RFC 7807 compliant `RestExceptionHandler` with ProblemDetail payloads and validation sub-errors.
- Non-invasive Spring Boot auto-configuration guarded by `ConditionalOnMissingBean` and configuration properties.
- MIT license, Maven Central metadata, source/javadoc/gpg build plugins.
- GitHub Actions workflow executing `mvn verify` on Java 21.
- Updated documentation with Quickstart, configuration reference, and mapping overview.

### Changed
- Default stack trace policy set to `NEVER`; enable optionally via configuration or `?trace=true` parameter.
- Logging stack migrated to `slf4j-api` (no direct `log4j-core`).

### Removed
- Legacy `ApiError` DTOs, `ErrorHandlerUtils`, and bundled `application.yaml` that forced unsafe defaults.
