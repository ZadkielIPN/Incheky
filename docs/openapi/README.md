# OpenAPI contract

The backend implementation is the source of truth for the HTTP contract. Springdoc exposes the generated document at:

- JSON: `/v3/api-docs`
- Swagger UI: `/swagger-ui.html`

## Automated export

The GitHub Actions workflow `.github/workflows/openapi-contract.yml` starts the backend against an ephemeral MySQL 8.4 service, retrieves `/v3/api-docs`, validates the resulting document with Redocly CLI, and publishes it as a workflow artifact named `incheky-openapi-<commit-sha>`.

The workflow does not deploy the application, change production data, or publish a manually maintained OpenAPI file. Its database and mail settings are temporary CI-only values.

## Downloading the contract

Open the successful **OpenAPI contract** workflow run in GitHub Actions and download its `incheky-openapi-<commit-sha>` artifact. Use that generated JSON when reviewing API changes in Angular and Android. Do not copy endpoint definitions into a client from memory; inspect the generated contract and backend DTO/controller implementation.

## Scope and limitations

- The document is generated from the exact backend revision being built, not fetched from the production deployment.
- A successful lint confirms OpenAPI document validity; it does not by itself prove behavioral compatibility with every client.
- Breaking-change comparison and automatic client consumption are intentionally separate follow-up steps. Do not treat this artifact as a compatibility-diff result.
- The backend currently accepts both bearer JWTs and the legacy `JSESSIONID` session while client rollout is coordinated. Public buyer account endpoints include registration, email verification, and password recovery; registration no longer returns an authenticated session.
- The generated document always reflects the code revision under test. Do not imply that the cross-client JWT rollout is complete merely because bearer authentication is documented.
