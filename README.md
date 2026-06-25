# surveillance-backend

Read-only **gateway + UI** for the surveillance platform. Serves the dashboard, the **People** view
(cross-camera person Re-ID + cloth-description search), and the **Admin** UI (add/manage cameras and
their per-camera feature toggles). Reads alerts/crowd from Postgres, person sightings from Qdrant,
and encodes cloth-search queries via Triton's CLIP text model.

Part of the surveillance platform:
- [streamprocess](https://github.com/keval69kev/streamprocess) — producer (writes the data this serves)
- **surveillance-backend** (this repo) — read API + dashboard/Admin UI (port `:8080`)
- [surveillance-contracts](https://github.com/keval69kev/surveillance-contracts) — shared JPA entities / DTOs

## Endpoints
- `GET /api/cameras`, `GET /api/crowd`, `GET /api/alerts` — dashboard data
- `GET /api/persons`, `/{id}/sightings`, `/search?q=&attr=` — People view + cloth search
- `GET/POST/PUT/DELETE /api/admin/cameras` — camera management (Admin UI)
- `WS /ws/alerts`, `/ws/crowd` — live updates
- Static SPA at `/`

## Build
`surveillance-contracts` must be installed to `~/.m2` first (see that repo), then:
```bash
./gradlew clean bootJar     # -> build/libs/surveillance-backend-0.0.1-SNAPSHOT.jar
```

## Run (local dev)
```bash
./gradlew bootRun           # http://localhost:8080
```
Connections (Postgres, Kafka, Qdrant, Triton, MediaMTX URLs) are in
`src/main/resources/application.properties` and overridable by env vars.

## Docker
A runtime image is published to `ghcr.io/keval69kev/surveillance-backend`. The full stack
(infra + both apps) runs from `streamprocess/docker-compose.deploy.yml`.
