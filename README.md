# Hospital Management System

[![CI](https://github.com/Sanjay-SRH/hms/actions/workflows/ci.yml/badge.svg)](https://github.com/Sanjay-SRH/hms/actions/workflows/ci.yml)

Full-stack hospital management system: patient registration, appointments,
consultation, billing, pharmacy and inpatient management.

## Tech stack
- Backend: Java 21, Spring Boot 4, Spring Security, Spring Data JPA, Flyway
- Databases: PostgreSQL (transactional data), MongoDB (audit log, clinical notes)
- Frontend: React, TypeScript, Vite, Tailwind CSS
- DevOps: Docker Compose, GitHub Actions

## Run locally
1. Start the databases: `docker compose up -d`
2. Backend: `cd backend/hms-backend` then `./mvnw spring-boot:run`
   Health check: http://localhost:8080/actuator/health
3. Frontend: `cd frontend`, `npm install`, `npm run dev`
   Open http://localhost:5173

## Progress

![Progress](https://img.shields.io/badge/progress-30%25-0f766e?style=for-the-badge)

`███░░░░░░░` **3 of 10 stages complete**

| # | Stage | Status |
|---|-------|--------|
| 0 | Project setup (Spring Boot, PostgreSQL, MongoDB, Docker, CI) | ✅ Done |
| 1 | Authentication, roles, audit log, user management | ✅ Done |
| 2 | Patient registration, duplicate detection, visits (OP/ER/IP) | ✅ Done |
| 2b | Live updates across screens | 🚧 In progress |
| 3 | Appointments and doctor schedules | ⬜ Planned |
| 4 | Consultation, EHR and prescriptions | ⬜ Planned |
| 5 | Billing | ⬜ Planned |
| 6 | Pharmacy | ⬜ Planned |
| 7 | Inpatient (beds, wards, discharge) | ⬜ Planned |
| 8 | Lab, nursing and dashboard | ⬜ Planned |
| 9 | Hardening and deployment | ⬜ Planned |

Each stage ships with live updates, so screens refresh for everyone signed in without a page reload.
