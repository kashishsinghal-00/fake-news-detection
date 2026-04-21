# Fake News Detection Web Application (Spring Boot)

Verifies user-provided news text by searching the open web (scraping + NLP), scoring similarity to results, and highlighting **outlet credibility** (trusted vs low-trust domains). Users **register / log in**; each check is **saved in MySQL** linked to the logged-in user.

## Features

- Google search scraping (HTML + Google News RSS fallback) — no paid APIs
- NLP: preprocessing, TF-IDF + cosine similarity, keyword overlap
- **JWT authentication** (`/api/auth/register`, `/api/auth/login`)
- **Protected** news check: `POST /api/check-news` (requires `Authorization: Bearer <token>`)
- **MySQL** persistence: `users`, `news_check_history`
- **Source credibility** per match: `TRUSTED`, `LOW_TRUST`, `UNKNOWN`
- **Web UI**: colorful landing (`/`), login, register, checker (`/app.html`)

## Prerequisites

- Java 17+
- MySQL 8+ on `localhost:3306`
- Database: create once in MySQL Workbench:

```sql
CREATE DATABASE IF NOT EXISTS fakenewsdata
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

## Configuration

Set environment variables before starting (Windows CMD example):

```bat
set MYSQL_PASSWORD=your_mysql_root_password
set APP_JWT_SECRET=your-very-long-random-secret-at-least-32-characters
```

- `MYSQL_PASSWORD` — required if your MySQL `root` user has a password (matches `spring.datasource.password` in `application.yml`).
- `APP_JWT_SECRET` — signing key for JWT (HS256); must be **at least 32 bytes** as UTF-8. If unset, a dev default in `application.yml` is used (change for production).

Optional: copy `application-local.example.yml` to `application-local.yml`, fill values, run with profile `local`.

## Run

```bat
cd path\to\capstone
.\mvnw.cmd spring-boot:run
```

Open **http://localhost:8080** — register, then open **Checker** from the nav or go to **http://localhost:8080/app.html**.

## API

### Register

`POST /api/auth/register`  
Body: `{ "email": "you@example.com", "password": "secret12" }`  
Response: `{ "email", "access_token", "token_type": "Bearer" }`

### Login

`POST /api/auth/login` — same body as register.

### Check news (authenticated)

`POST /api/check-news`  
Headers: `Authorization: Bearer <access_token>`  
Body: `{ "newsText": "..." }`  
Response:

```json
{
  "status": "Likely Real",
  "confidence": 85.5,
  "matched_sources": [
    {
      "title": "...",
      "url": "https://...",
      "similarity_score": 42.1,
      "source_credibility": "TRUSTED",
      "outlet_domain": "example.com"
    }
  ]
}
```

## Project layout (main)

- `entity/` — `User`, `NewsCheckHistory`
- `security/` — JWT filter, `JwtService`, `CustomUserDetailsService`
- `config/` — `SecurityConfig`, `RestAuthEntryPoint`
- `controller/` — `AuthController`, `NewsCheckApiController`
- `service/` — detection, scraping, history, credibility
- `static/` — `index.html`, `login.html`, `register.html`, `app.html`, `css/theme.css`, `js/`

## Notes

- Google HTML layout changes can break scraping; RSS fallback improves resilience.
- This is a **heuristic** academic tool, not a legal or journalistic verdict.
- Do **not** commit real passwords or secrets; use env vars or `application-local.yml` (gitignored).
