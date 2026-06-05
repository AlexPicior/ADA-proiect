# ADA Parking System

## Overview
This repository contains a distributed parking management project with a Java Spring Boot backend and a React frontend.

## Implemented features
- User authentication via backend `/api/users/login`
- Password-protected default accounts for `admin` and `user`
- Parking spot listing from `/api/parking-spots`
- Reservation creation via `/api/reservations`
- Real-time updates over server-sent events via `/api/stream`
- Conflict-safe reservation handling with transactional spot locking
- User-specific notifications via `/api/notifications/user/{userId}`
- AI recommendation endpoint `/api/ai/recommend` using live available spot data and proximity heuristics
- Admin monitoring dashboard with metrics and peer sync status
- Docker compose configuration for regional backend services with unique host ports
- Production PostgreSQL deployment and HTTPS gateway support via `docker-compose.yml`

## Default credentials
- admin / admin
- user / user

## Architecture
- `backend/`: Spring Boot application with REST controllers for users, parking spots, reservations, notifications, AI, and sync
- `frontend/`: React application with login and dashboard views
- `db-central` / `db-north`: PostgreSQL instances for regional data storage
- `backend-central` / `backend-north`: regional backend services

## Running locally
### Backend
From `backend/`:
```bash
mvn spring-boot:run
```

### Frontend
From `frontend/`:
```bash
npm install
npm start
```

The frontend uses `REACT_APP_API_URL` to locate the backend. In development the proxy in `frontend/package.json` forwards API calls to `http://localhost:8080`.

## Docker
- `backend/docker-compose.yml` now exposes `backend-central` on `8080` and `backend-north` on `8081`
- `frontend/docker-compose.yml` sets `REACT_APP_API_URL=http://host.docker.internal:8080` so the frontend container can reach a backend exposed on the host

## HTTPS deployment path (TLS-ready)
The root `docker-compose.yml` includes an Nginx reverse proxy that terminates TLS and routes traffic to frontend and regional backends.

- HTTPS gateway: `https://localhost:8443`
- HTTP redirect gateway: `http://localhost:8088` (redirects to HTTPS)
- Regional API routing through gateway:
	- Central: `/api/central/...`
	- North: `/api/north/...`

### TLS certificate setup
Create certificate files under `infra/nginx/certs/`:

- `cert.pem`
- `key.pem`

Example self-signed certificate (OpenSSL):

```bash
openssl req -x509 -nodes -days 365 -newkey rsa:2048 -keyout infra/nginx/certs/key.pem -out infra/nginx/certs/cert.pem -subj "/CN=localhost"
```

Then run:

```bash
docker compose up --build
```

The frontend can use `REACT_APP_GATEWAY_URL=https://localhost:8443` to ensure API calls are made over HTTPS via the gateway.

## What still needs to be completed
- Mobile Android/Kotlin app
- Expanded admin analytics in the web UI
- Further hardening of distributed sync for production-scale multi-region deployments
- Optional external AI service integration beyond the current live recommendation heuristic
- Additional role-based access policies beyond the current admin/user model

## Notes
This project now supports a working login -> dashboard flow with reservations, notifications, and map visualization, but the full distributed architecture and mobile client are still future work.
