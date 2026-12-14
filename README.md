# Team Notes API

A Java 17 REST service for creating and sharing notes within small teams. Each team's notes are scoped to its team ID, and every request is authenticated with that team's API key.

## Run it

Requirements: JDK 17+ and Maven 3.9+.

```sh
export NOTES_TEAM_API_KEYS='alpha:replace-with-a-long-random-secret,beta:another-long-random-secret'
mvn spring-boot:run
```

The service listens on `http://localhost:8080`. Notes persist in the local H2 database at `./data/notes`; set `NOTES_DB_PATH` to change the database path. The service refuses to start without at least one configured team key. Store real keys in a secret manager, not in source control. Key entries use comma-separated `team-id:secret` pairs; team IDs may contain letters, numbers, `_` and `-`, and secrets must not contain commas.

## API

All routes require `X-Team-API-Key`. The key must belong to the team in the URL. Invalid or missing keys receive `401`; a note that does not exist in that team returns `404`.

| Method | Path | Behavior |
|---|---|---|
| `POST` | `/api/teams/{teamId}/notes` | Create a note (`201` and `Location`) |
| `GET` | `/api/teams/{teamId}/notes` | List notes, newest updated first |
| `GET` | `/api/teams/{teamId}/notes/{id}` | Get a note |
| `PUT` | `/api/teams/{teamId}/notes/{id}` | Replace title and content |
| `DELETE` | `/api/teams/{teamId}/notes/{id}` | Delete a note (`204`) |

Create and replace bodies are JSON:

```json
{"title":"Project kickoff","content":"Decisions and next steps"}
```

Titles are required and limited to 200 characters; content is required and limited to 100,000 characters. Listing supports `page` (zero-based, default `0`) and `size` (default `50`, maximum `100`). Responses include timestamps in UTC and list pagination metadata. Errors use `application/problem+json`.

Example:

```sh
curl -H 'X-Team-API-Key: replace-with-a-long-random-secret' \
  -H 'Content-Type: application/json' \
  -d '{"title":"Project kickoff","content":"Decisions and next steps"}' \
  http://localhost:8080/api/teams/alpha/notes
```

## Design choices and tradeoffs

1. **Team-scoped routes and per-team keys.** Every database lookup includes the team ID, so knowing another team's note ID is not enough to read or change it. Keys are compared in constant time and configured outside the source tree. This is intentionally a small service-level authentication model: it does not identify individual users, manage membership, or support key rotation. For a larger deployment, I would replace it with an identity provider, user accounts, and explicit team membership/roles.
2. **Spring Boot, JPA, and file-backed H2.** This keeps the API, validation, persistence, and local setup familiar and quick to run without an external database. H2 is a good local/small deployment default, not a claim that embedded storage is ideal for production or concurrent replicas. With more time or production requirements, I would move to PostgreSQL, add schema migrations, and make backup/restore operationally explicit.
3. **Bounded pagination and simple replacement semantics.** Listing has a stable newest-updated-first order and a maximum page size to avoid unbounded responses. `PUT` replaces both editable fields and concurrent edits are last-write-wins. I would add ETags/optimistic locking and perhaps search if users need conflict detection or larger note collections; for now, that is extra API and client complexity.

## Tests

```sh
mvn test
```

Integration tests exercise CRUD, validation, team isolation, and team-key authentication against an isolated in-memory H2 database.

## If I had more time

I would add user identity and team membership, PostgreSQL plus Flyway migrations, optimistic concurrency, and operational health/metrics. I would stop treating team API keys as a sufficient user-authentication mechanism once the service moved beyond a trusted internal prototype.

## Publishing

This starter directory did not include a GitHub remote. To publish it, create a GitHub repository and run:

```sh
git init
git add .
git commit -m "Build team notes REST API"
git branch -M main
git remote add origin https://github.com/<your-account>/<your-repository>.git
git push -u origin main
```
