# Sylvie

**Sylvie** is an Android app that scans a product's barcode and tells you how healthy it is, and whether it is safe *for you*. Products get a 0–100 score based on the risk level of their ingredients. The result is then personalised with your allergies, intolerances and preferences.

The backend is a set of **Spring Boot microservices** behind an API Gateway, backed by PostgreSQL. It runs with Docker Compose or Kubernetes.

## Features

- **Barcode scanning** with CameraX and ML Kit.
- **Health score (0–100)** and a classification: `BUENO`, `RIESGO_BAJO`, `REGULAR`, `RIESGO_ALTO` or `MALO`.
- **Personal restrictions:** allergies, intolerances and preferences, matched against the product's real ingredients. Matching ignores case and accents, so `mani` matches `Maní`.
  - An allergy makes the product `NO_APTO`.
  - An intolerance makes it `USAR_CON_PRECAUCION`.
  - A preference is mentioned in the reason.
- **History** of scans and recommendations, plus a statistics screen.
- **Offline-first:** results are cached in a local SQLite database and synced later.

## Architecture

```mermaid
flowchart LR
    app[Android app<br/>Kotlin · Retrofit · ML Kit · SQLite] -->|HTTP| gw[API Gateway :8080<br/>Spring Cloud Gateway]
    gw --> us[ms-usuarios :8082<br/>accounts · restrictions]
    gw --> pr[ms-productos :8081<br/>products · ingredients]
    gw --> an[ms-analisis :8083<br/>scoring]
    gw --> re[ms-recomendaciones :8084<br/>personalised verdict]
    an --> pr
    re --> us
    re --> an
    re --> pr
    us & pr & an & re --> db[(PostgreSQL<br/>one schema per service)]
```

| Service | Responsibility | Main endpoints |
|---|---|---|
| `ms-usuarios` | Registration, login (BCrypt), dietary restrictions | `POST /api/usuarios/registro`, `POST /api/usuarios/login`, `GET\|POST /api/usuarios/restricciones/{id}`, `DELETE /api/usuarios/restricciones/{id}/{ingrediente}` |
| `ms-productos` | Product catalogue and ingredient risk levels | `GET /api/productos/barras/{codigo}` |
| `ms-analisis` | Score: starts at 100, each HIGH-risk ingredient −25 and each MEDIUM −10 | `POST /api/analisis/analizar` |
| `ms-recomendaciones` | Combines the score with the user's restrictions and stores the history | `POST /api/recomendaciones/generar`, `GET /api/recomendaciones/historial/{id}` |
| `api-gateway` | Single entry point, routing and CORS | `/api/**` |

## Tech stack

| Area | Technology |
|---|---|
| Mobile | Kotlin, Fragments + Navigation, Retrofit, OkHttp, CameraX, ML Kit, SQLite |
| Backend | Java 17, Spring Boot 4, Spring Cloud Gateway, Spring Data JPA, Spring Security Crypto |
| Data | PostgreSQL 15 |
| Infrastructure | Docker (multi-stage builds), Docker Compose, Kubernetes |
| Tests | JUnit 5, Mockito, `MockRestServiceServer` (backend); JUnit 4 (app) |

## Getting started

### Backend with Docker Compose

```bash
cd docker
cp .env.example .env            # set POSTGRES_PASSWORD; use POSTGRES_PORT=5433 if 5432 is taken
docker compose up -d --build    # builds the 5 services and seeds the database from init.sql
curl http://localhost:8080/api/productos/barras/7751731157350
```

### Android app

1. Open `sylvie-app/` in Android Studio.
2. Point the app at your gateway in `sylvie-app/local.properties`:

   ```properties
   sylvie.apiUrl=http://192.168.1.50:8080/   # your PC's LAN IP, for a physical phone
   ```

   Without this line the app uses `http://10.0.2.2:8080/`, which is the host's localhost as seen from the Android emulator.
3. Build and run: `./gradlew installDebug`.

### Kubernetes

```bash
NAMESPACE=sylvie POSTGRES_PASSWORD='change-me' ./k8s/deploy.sh
# the gateway is exposed on NodePort 30001 → sylvie.apiUrl=http://<node-ip>:30001/
```

The script creates the namespace, a Secret with the database credentials and a ConfigMap built from `docker/init.sql`, then applies the manifests in `k8s/`. Images are pulled from `IMAGE_REGISTRY` (default `fhendedrox`).

### Tests

```bash
(cd ms-usuarios && ./mvnw test)   # same for ms-analisis and ms-recomendaciones
(cd sylvie-app && ./gradlew testDebugUnitTest)
```

## Project structure

```
api-gateway/          Spring Cloud Gateway (routes in application.yml, configured by env vars)
ms-usuarios/          Accounts and restrictions
ms-productos/         Product and ingredient catalogue
ms-analisis/          Scoring service
ms-recomendaciones/   Personalised recommendations and history
docker/               docker-compose.yml, .env.example, init.sql (schema + seed data)
k8s/                  Kubernetes manifests and deploy.sh
sylvie-app/           Android app (Kotlin)
```

## Status and roadmap

This is a working prototype. Known limitations:

- The login token is an opaque session id. It is **not yet a JWT** and the gateway does not validate it.
- Only 13 of the 43 seeded products have their ingredient list, so the rest get a neutral score.

The plan, including JWT authentication, the Open Food Facts integration, configurable scoring rules and an iOS version with Kotlin Multiplatform, is in [ROADMAP.md](ROADMAP.md) (in Spanish).

## Author

**Santiago Cusirramos** ([@SantiagoCusirramos](https://github.com/SantiagoCusirramos)).
