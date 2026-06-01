# ADA Parking System

## Overview
This repository contains a distributed parking management project with a Java Spring Boot backend and a React frontend.

## Implemented features
- User authentication via backend `/api/users/login` and `/api/users/register`
- Parking spot listing from `/api/parking-spots`
- Reservation creation via `/api/reservations`
- User-specific notifications via `/api/notifications/user/{userId}`
- AI recommendation endpoint `/api/ai/recommend`
- CORS support for frontend/backend communication
- Docker compose configuration for regional backend services with unique host ports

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

## What still needs to be completed
- Mobile Android/Kotlin app
- Full admin interface for monitoring and analytics
- True distributed backend coordination and sync between regions
- External AI service integration instead of a mock recommendation
- Secure authentication, authorization, and password hashing
- Real-time parking availability status and reservation conflict handling

## Notes
This project now supports a working login -> dashboard flow with reservations, notifications, and map visualization, but the full distributed architecture and mobile client are still future work.
