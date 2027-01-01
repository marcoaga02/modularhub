<picture>
    <source media="(prefers-color-scheme: dark)" srcset="src/main/modularhub-ui/public/logo-full-dark.svg">
    <img src="src/main/modularhub-ui/public/logo-full.svg" alt="ModularHub" height="80">
</picture>

[![Coverage Status](https://coveralls.io/repos/github/marcoaga02/modularhub/badge.svg?branch=develop)](https://coveralls.io/github/marcoaga02/modularhub?branch=develop)
[![Java CI with Maven on Linux - PR](https://github.com/marcoaga02/modularhub/actions/workflows/pr.yml/badge.svg)](https://github.com/marcoaga02/modularhub/actions/workflows/pr.yml)
![Jenkins and SonarQube](https://img.shields.io/github/checks-status/marcoaga02/modularhub/develop?label=Jenkins%20%2B%20Sonar)

# modularhub

Monorepo with a Spring Boot backend and an Angular frontend, meant to run alongside Postgres and Keycloak.

## Tech stack

- Backend: Java 25, Spring Boot 4.0, Hibernate, MapStruct, Lombok
- Frontend: Angular 21, PrimeNG 21, Tailwind CSS 4, TypeScript 5.9, ngx-translate
- Infrastructure: PostgreSQL 17, Keycloak 26, Mailpit
- Tests: JUnit 5, Mockito, AssertJ, Testcontainers, Vitest; JaCoCo and PIT mutation testing (80% threshold)

## Project structure

The backend lives at the root of the repository (`pom.xml`, `src/main/java`, `src/main/resources`). The Angular frontend
lives in `src/main/modularhub-ui` and is its own project with its own `package.json`.

## Prerequisites

Building everything only requires Java 25 and Maven (or the `./mvnw` wrapper included in the repo). Node and npm don't
need to be installed manually: the Maven plugin downloads them on its own into a temporary folder under `target/` during
the build.

Running the application also requires Docker and Docker Compose, used to start Postgres and Keycloak, and Node with npm
(the build uses Node 22.20.0) for the frontend in development mode.

## Quick start

From the root of the repository:

```bash
cp .env.example .env
docker compose up -d
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run -Dskip.ui=true
```

In another terminal:

```bash
cd src/main/modularhub-ui
npm install
npm start
```

Then open `http://localhost:4200` and log in with `admin` / `admin`: the password must be changed at the first login.

The only required environment variable is `MODULARHUB_BACKEND_CLIENT_SECRET`, already set in `.env.example` with a value
that works locally. The others are optional, see [Configuration](#configuration).

## Configuration

The development credentials for Postgres and Keycloak (`modularhub`/`modularhub` for the database, `admin`/`admin` for
the Keycloak admin) are already hardcoded in `compose.yaml` and have a matching default in `application.yaml`. For local
development you don't need to create or export any environment variable for these.

All the configurable variables are listed and described in `.env.example`: copy it to `.env` at the root of the repo
(gitignored) and fill it in. The only required one is the Keycloak client secret used by the backend, which has no
default on purpose:

```
MODULARHUB_BACKEND_CLIENT_SECRET=<your-client-secret>
```

The same secret is used by Keycloak when it imports the realm (see [Keycloak realm](#keycloak-realm)), so you can pick
any value.

Emails (e.g. password reset) are sent by Keycloak. By default they go to [Mailpit](https://mailpit.axllent.org/),
started by `compose.yaml`, so nothing is delivered for real and every message is visible at `http://localhost:8025`. To
use a real SMTP provider set the `MODULARHUB_SMTP_*` variables described in `.env.example`.

`docker compose` reads `.env` automatically, but Maven doesn't: export the variables before starting the backend.

```bash
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
```

Without the variable set, the application fails to start because Spring can't resolve the placeholder.

## Running locally

Docker compose is not started automatically by the backend: you need to bring it up by hand before launching the
application.

```
docker compose up -d
```

This starts Postgres (port 5432), Keycloak (port 8090, admin console at `/admin`) and Mailpit (web UI on port 8025, SMTP
on port 1025), with the development credentials already in place.

To start again from scratch, for example after a change to the database schema, run `docker compose down -v` and then
`docker compose up -d`. The `-v` flag deletes the Postgres volume, which holds both the application database and the
Keycloak one: users, roles, projects and tasks are lost, and Keycloak imports the realm again.

### Keycloak realm

On startup Keycloak imports the `modularhub` realm from `keycloak/import/modularhub-realm.json`, with:

- the `modularhub-frontend` public client and the `modularhub-backend` confidential client (service account with
  `realm-admin`), whose secret is `MODULARHUB_BACKEND_CLIENT_SECRET`
- an initial user `admin` / `admin`, who must change the password at the first login
- the SMTP server, taken from the `MODULARHUB_SMTP_*` variables (Mailpit by default)
- the login pages and the emails in English and Italian, with the ModularHub theme

The import only happens if the realm doesn't exist yet: an existing realm is left untouched. To apply changes made to
the file, delete the `modularhub` realm from the admin console (or the whole `keycloak` database) and restart Keycloak
with `docker compose restart keycloak`. The `keycloak` database is created by `init-keycloak-db.sql` only when the
Postgres volume is initialized for the first time: with an older volume, create it by hand or recreate the volume.

The theme is in `keycloak/themes/modularhub`, mounted by `compose.yaml` in `/opt/keycloak/themes`. It extends the default
Keycloak themes with its own CSS, images, fonts and messages, without overriding the templates.

The realm contains no application roles or groups: roles and permissions of the modules are stored in the application
database. The system role `ADMIN` is created on startup and grants every permission; when the user configured in
`MODULARHUB_INITIAL_ADMIN_USERNAME` (default `admin`) logs in and there is no active administrator, it is assigned the
`ADMIN` role.

The realm file is covered by `ModularhubRealmIT`, which imports it in the test Keycloak and checks that it contains no
plugin permission as realm role, no groups, and the `admin` user.

You can then launch the backend (with `MODULARHUB_BACKEND_CLIENT_SECRET` set, see Configuration above):

```
./mvnw spring-boot:run
```

The backend responds on `http://localhost:8080/api`.

For the frontend in development mode, with hot reload:

```
cd src/main/modularhub-ui
npm install
npm start
```

The frontend responds on `http://localhost:4200`.

## Full build

```
./mvnw clean package
```

This builds both the backend and the frontend and produces a single executable jar in `target/`, with the Angular app
already compiled and served as a static resource by the backend.

The jar can't be used as a complete application yet: the production configuration of the frontend
(`src/main/modularhub-ui/src/environments/environment.ts`) has no API and Keycloak addresses. Until then run the backend
and `npm start` as described in [Running locally](#running-locally).

If you want to skip the frontend build (for example to speed up a backend-only test cycle), pass `-Dskip.ui=true`:

```
./mvnw clean package -Dskip.ui=true
```

## Tests

```
./mvnw verify
```

Runs backend unit tests, integration tests (in `src/it`) and frontend tests. The integration tests are based on
Testcontainers, so Docker needs to be running, but you don't need to start the compose stack by hand: the containers are
managed directly by the tests. Pass `-Dskip.ui=true` to exclude the frontend, `-Pjacoco` to generate the coverage report
in `target/site/jacoco`.

Mutation testing with PIT:

```
./mvnw verify -Pmutation-testing
```

Frontend tests only:

```
cd src/main/modularhub-ui
npm test
npm run test:coverage
```

## Continuous integration

- Jenkins (multibranch pipeline, `Jenkinsfile`) builds every push: `verify` with JaCoCo, coverage sent to Coveralls,
  SonarQube analysis of backend and frontend
- GitHub Actions (`.github/workflows/pr.yml`) runs `verify` with mutation testing on pull requests
