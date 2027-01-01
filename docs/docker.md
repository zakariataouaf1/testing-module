# Docker

## Start the application

```bash
cp .env.example .env      # then set DB_PASSWORD in .env
docker compose up --build
```

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- Health: http://localhost:8080/actuator/health

PostgreSQL starts first. The API only starts once the database is healthy.

## Persistence test

The data is stored in the named volume `stockflow_db-data`, outside the containers.

```bash
curl -X POST http://localhost:8080/api/suppliers -H "Content-Type: application/json" \
  -d '{"name":"Atlas Tech","email":"contact@atlas.ma"}'
docker compose down
docker compose up -d --wait
curl http://localhost:8080/api/suppliers
```

**Result:** the supplier is still there after the containers were removed and recreated.

`docker compose down -v` also deletes the volume, and therefore all the data.

## Incident: wrong database password

**Simulation:** after a first successful start, change `DB_PASSWORD` in `.env`, then run `docker compose up -d`.

**Symptom:** `docker compose ps -a` shows the database healthy but the API as `Exited (1)`.

**Diagnosis:** `docker compose logs api` shows:

```
FATAL: password authentication failed for user "stockflow"
```

**Cause:** PostgreSQL saves the password in its volume the first time it starts. Changing `.env` later
changes the password used by the API, but not the one stored in the database.

**Resolution:** put the original password back in `.env` and run `docker compose up -d` again.
The API becomes healthy and the data is intact.
