# Free-tier deployment

This repository is prepared for a Render static site and free Docker web service,
with PostgreSQL and private S3-compatible image storage hosted by Neon. The
Blueprint does not create a Render database, persistent disk, or paid add-on.
No cloud resources are created and deployments are not triggered automatically.

This setup is for a portfolio/demo application, not real patient information or
clinical production use. Render's free web service can sleep when idle and has
ephemeral local storage. Free-tier quotas, availability, and provider terms can
change; stop if a dashboard asks you to select a paid plan, add-on, or billing
option you did not intend to use.

## 1. Create the Neon resources

1. Create a **new free Neon project** in a region near the Render service (Ohio
   is the Render Blueprint region). Do not point this deployment at a database
   containing data you need to keep.
2. Copy the pooled PostgreSQL connection details from Neon. Set `DB_URL` in
   Render to the JDBC form
   `jdbc:postgresql://<Neon-host>/<database>?sslmode=require` using the same
   host, database, and any required query parameters from Neon. Set `DB_USER`
   and `DB_PASSWORD` to the matching role credentials. Keep these values out of
   Git and local screenshots/logs.
3. Create a **private** Neon Object Storage bucket. Record its bucket name, S3
   endpoint, region, access key, and secret key. Use the scoped bucket
   credentials Neon provides, not account credentials.

The initial Flyway migration creates the schema only in an empty database.
It does not import or delete local H2/PostgreSQL data and is not a baseline
migration for an existing schema. If you need to retain or import data, stop
before connecting it and arrange a verified backup and a separate migration
plan first.

## 2. Connect the GitHub repository to Render

1. Review the complete Git diff and ensure no `.env` files, credentials,
   `backend/data`, or `backend/uploads` are staged.
2. Push the reviewed project to your GitHub repository yourself.
3. In Render, create a **Blueprint** from that repository and select the
   repository root `render.yaml`.
4. Confirm both services show the **Free** plan:
   - `meddibuddy-api`: Docker/Spring Boot backend
   - `meddibuddy-web`: static React/Vite frontend
5. When prompted for values marked `sync: false`, enter the environment values
   below. `JWT_SECRET` is configured for Render to generate. Keep automatic
   deploys off; the Blueprint sets `autoDeployTrigger: 'off'`.

No Render PostgreSQL service is required. Do not add a paid disk or service.

## 3. Set backend environment variables

Set these on `meddibuddy-api` in Render:

| Variable | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres,production` (set by the Blueprint) |
| `DB_URL` | Neon pooled JDBC URL with `sslmode=require` |
| `DB_USER` / `DB_PASSWORD` | Neon database role credentials |
| `DB_POOL_MAX_SIZE` | `5` (set by the Blueprint) |
| `JWT_SECRET` | Generated secret; never reuse the development default |
| `CORS_ALLOWED_ORIGINS` | Exact HTTPS origin of `meddibuddy-web`, without a trailing slash |
| `APP_ADMIN_EMAIL` | Email for the initial demo administrator |
| `APP_ADMIN_PASSWORD` | Unique password of at least 12 characters |
| `APP_STORAGE_PROVIDER` | `neon-s3` (set by the Blueprint) |
| `AWS_ENDPOINT_URL_S3` | Neon Object Storage S3 endpoint |
| `AWS_REGION` | Region shown for that Neon bucket |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | Scoped Neon bucket credentials |
| `NEON_STORAGE_BUCKET` | Private bucket name |

The initial admin is seeded only when the configured email does not already
exist. Save the generated JWT and Neon credentials in a password manager.
Do not put them in the frontend, source files, or GitHub Actions variables
unless a future workflow specifically needs them.

Production uses Flyway migrations and Hibernate schema validation; it does not
run `ddl-auto=update`. Flyway is disabled outside the production profile so
local H2 files are not migrated. The production profile also requires the JWT,
database, CORS, and object-storage configuration rather than silently relying
on development defaults. API documentation endpoints are disabled in
production.

## 4. Configure the frontend and CORS

Render assigns each service an HTTPS `onrender.com` origin. Set:

- `VITE_API_URL` on `meddibuddy-web` to the full backend origin, for example
  `https://meddibuddy-api.onrender.com`, with no trailing slash.
- `CORS_ALLOWED_ORIGINS` on `meddibuddy-api` to the exact frontend origin, for
  example `https://meddibuddy-web.onrender.com`, with no trailing slash.

Use the actual URLs displayed in your Render dashboard; service names can be
unavailable or differ from these examples. `VITE_API_URL` is embedded at
frontend build time, so after changing it, trigger a manual frontend deploy.
After changing `CORS_ALLOWED_ORIGINS`, trigger a manual backend deploy/restart.
The Blueprint already includes the SPA rewrite to `/index.html`.

The backend is configured to use Render's assigned `PORT`. The health check is
`/api/health`. Image uploads in production go to the private Neon bucket and are
served through the backend; the bucket credentials are never sent to the
browser. The current public image route is intended only for public doctor
profile photos. Do not upload patient documents or other sensitive records
through this endpoint. The local filesystem upload mode remains available for
local development only.

## 5. Deploy and smoke-test

After the environment values and assigned origins are correct, manually deploy
the backend and frontend from their Render service pages. Check:

1. `https://<backend-origin>/api/health` returns `{"status":"ok",...}`.
2. The frontend loads, and its doctor directory/stats requests succeed.
3. Register and log in using a throwaway demo patient; check that protected
   appointment requests require authentication.
4. Log in with the configured demo admin and test a small, non-sensitive image
   upload; confirm it is readable after an API restart.
5. Book and cancel a demo appointment, then inspect the dashboard and API logs
   for errors.

Do not test with real patient records, medical documents, or payment details.
The project currently seeds illustrative doctors and does not implement
credential verification or a complete healthcare compliance program. A public
deployment is not evidence that those capabilities exist.

## Configuration files

- `render.yaml`: free Render services, environment prompts, and SPA rewrite.
- `backend/Dockerfile`: Java 17 multi-stage image build.
- `backend/src/main/resources/application-production.properties`: production
  secrets, CORS, pool, migration, and schema-validation settings.
- `backend/src/main/resources/db/migration/V1__initial_schema.sql`: initial
  schema for a new database.
