# StockFlow

REST API for stock and order management: products, suppliers, stock movements, orders and low-stock alerts.

**Stack:** Java 21, Spring Boot 3, PostgreSQL, Flyway, Docker, Kubernetes, GitHub Actions.

## Build and test

Requires Java 21, Maven and a running Docker (used by the integration tests).

```bash
mvn clean verify
```

The coverage report is generated in `target/site/jacoco/index.html`.

## Git workflow

- `main`: production, `develop`: integration, `feature/STAC-<n>-<name>`: one branch per Jira ticket.
- Every change goes through a pull request to `develop`, reviewed by another member with a green CI.
- Commit messages follow Conventional Commits (`feat:`, `fix:`, `test:`, `ci:`, `docs:`).
