# Testing Scaffold

This folder contains testing layers for the payment API.

## Layers

- `unit/` - unit test placeholders
- `integration/` - integration tests using Testcontainers
- `e2e/` - end-to-end tests against actual infra
- `performance/k6/` - load/performance tests
- `testdata/` - shared fixtures/payloads

## Notes

- Keep test code separated by layer.
- Reuse shared payloads from `testdata/`.
- CI should run unit + integration on PRs, and performance/e2e on controlled environments.
