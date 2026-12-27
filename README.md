# MeddiBuddy

MeddiBuddy is a full-stack healthcare appointment application built with React, Vite, Java 17, Spring Boot, Spring Security, JWT, JPA/Hibernate, and PostgreSQL or H2.

See [DEPLOYMENT.md](./DEPLOYMENT.md) for the prepared free-tier Render + Neon deployment steps and important data/privacy limitations. No cloud resources are created automatically.

## Features

- Patient registration and login
- JWT-protected appointment APIs
- Searchable doctor directory
- Live booked-slot availability
- Appointment confirmation and cancellation
- Appointment rescheduling and stable booking references
- Admin-only doctor management and image uploads
- Responsive desktop and mobile interface
- Consistent API validation and error responses

## Requirements

- Java 17+
- Maven 3.8+
- Node.js 20+
- npm
- PostgreSQL for the PostgreSQL profile

## Run locally with H2

From one terminal:

```powershell
cd "E:\hospital-management\backend"
$env:SPRING_PROFILES_ACTIVE="h2"
mvn spring-boot:run
```

From another terminal:

```powershell
cd "E:\hospital-management\frontend"
npm install
npm run dev
```

Open `http://localhost:5173`. The backend runs at `http://localhost:8080`.

## Run with PostgreSQL

Create a PostgreSQL database and configure environment variables. No database credentials should be committed.

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/meddibuddy"
$env:DB_USER="postgres"
$env:DB_PASSWORD="<your-password>"
$env:SPRING_PROFILES_ACTIVE="postgres"
$env:JWT_SECRET="<random-secret-at-least-32-bytes>"
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173,http://127.0.0.1:5173"
$env:APP_ADMIN_EMAIL="admin@example.com"
$env:APP_ADMIN_PASSWORD="<strong-password-at-least-12-characters>"
cd "E:\hospital-management\backend"
mvn spring-boot:run
```

For a separate frontend API origin, create `frontend/.env`:

```text
VITE_API_URL=http://localhost:8080
```

The repository includes `.env.example` files for both the backend and frontend.

## API

- `GET /api/health`
- `GET /api/public/stats`
- `GET /api/doctors`
- `GET /api/doctors/search?q=&specialty=&city=&minFee=&maxFee=&minExperience=&maxExperience=&availableOn=YYYY-MM-DD&sort=&page=&size=`
- `GET /api/doctors/{id}`
- `GET /api/doctors/{id}/availability?date=YYYY-MM-DD`
- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/appointments`
- `GET /api/appointments/my`
- `PATCH /api/appointments/{id}/reschedule`
- `PATCH /api/appointments/{id}/cancel`
- `GET /api/admin/dashboard`
- `GET|POST|PUT|DELETE /api/admin/doctors`
- `POST /api/admin/uploads`

Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

The bundled doctor profiles are illustrative development seed data, not a real directory. The application does not currently have a doctor credential-verification or patient-review workflow, so it does not present doctors as verified or show seeded ratings as patient reviews.

## Validation

Backend:

```powershell
cd "E:\hospital-management\backend"
mvn test
```

Frontend:

```powershell
cd "E:\hospital-management\frontend"
npm run build
```
