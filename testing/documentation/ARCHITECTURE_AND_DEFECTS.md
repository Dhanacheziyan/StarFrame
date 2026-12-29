# StarFrame — Architecture & Defect Audit Report

**Generated:** 2026-12-29  
**Repository:** `https://github.com/Dhanacheziyan/StarFrame` (branch: `main`)  
**Workspace:** `c:\Users\Dhanacheziyan\AndroidStudioProjects\StarFrame`

---

## 1. Detected Architecture

| Layer | Technology | Path |
|---|---|---|
| **Mobile App** | Android (Java 17, XML, Gradle, `compileSdk 35`, `minSdk 24`, `targetSdk 35`, Material Components, Media3 ExoPlayer, Retrofit + Gson, Firebase Messaging, Google Play Services Auth) | `frontend/` |
| **Web App** | Responsive Vanilla HTML5 / CSS3 / JavaScript ES6 (served directly by Django for zero CORS) | `web app/` |
| **Backend API** | Python 3.12 + Django 5.x + Django REST Framework + SimpleJWT | `backend/` |
| **Database** | Multi-tier: `DATABASE_URL` (PostgreSQL in Render cloud) → MySQL (`utf8mb4`) → SQLite (`db.sqlite3` local dev fallback) | `backend/starframe_backend/settings.py` |
| **AI Service** | Google Gemini multimodal API via server-side proxy (`POST /api/cineai/`, key strictly in `backend/.env`) | `backend/api/views.py` |
| **Email / OTP** | Gmail SMTP 6-digit OTP (`POST /api/auth/send-otp/`, `POST /api/auth/verify-otp/`) | `backend/api/otp_views.py` |
| **Auth Flow** | Unified SimpleJWT (`access` 1d, `refresh` 7d), Google Sign-In (`POST /api/auth/google/`), Retrofit `Authorization: Bearer <token>` interceptor (`ApiClient.java`), Web `authHeaders()` | `frontend/.../network/ApiClient.java`, `web app/app.js` |
| **Cloud Deploy** | Render Blueprint (`render.yaml`, `backend/Procfile`, WhiteNoise optional middleware, Gunicorn) | `render.yaml`, `backend/Procfile` |

---

## 2. Authentication & Security Architecture Verification

- **Mobile Retrofit Interceptor (`ApiClient.java`):** Automatically attaches `Authorization: Bearer <JWT>` from `TokenManager.getAccessToken(appContext)` on every API call.
- **Web Auth Headers (`app.js`):** Reads `sf_web_tokens.access` from `localStorage` and attaches `Authorization: Bearer <JWT>` on authenticated endpoints (`follow/requests`, `notifications`, `users/<id>/follow`, `auditions/post`, etc.).
- **Default DRF Permission (`settings.py`):** `IsAuthenticated` globally — only explicitly declared public routes use `AllowAny` (`register`, `login`, `send-otp`, `verify-otp`, `google`, `users/search`, `cineai`).
- **Secrets Handling:** `.gitignore` ignores `.env`, `*.env`, `db.sqlite3`, `media/`, `staticfiles/`, `*.keystore`, `*.jks`, and `google-services.json`.

---

## 3. Honest Audit Findings (Zero Breaking Changes Applied)

> Per strict rules, no app/website UI or breaking backend behavior was modified without your permission.

| ID | Severity | Area | Finding | Recommended Safe Fix |
|---|---|---|---|---|
| **AUD-001** | **High** | Security / Secrets | Previously pasted `CINEAI_API_KEY` & Gmail App Password should be rotated before Play Store release. | Regenerate both keys in Google AI Studio / Google Account and update `backend/.env` & Render env vars. |
| **AUD-002** | **Medium** | Android Security | `TokenManager` uses standard `SharedPreferences` instead of `EncryptedSharedPreferences`. | Migrate JWT token storage to `androidx.security:security-crypto` (`EncryptedSharedPreferences`) after your approval. |
| **AUD-003** | **Medium** | Android Network | `network_security_config.xml` permits cleartext HTTP for local dev hosts (`10.0.2.2`, `10.206.60.69`, `localhost`, `127.0.0.1`). | Acceptable for dev; remove `10.206.60.69` & cleartext dev IPs in release build variant once HTTPS Render URL is live. |
| **AUD-004** | **Medium** | API Hardening | `POST /api/cineai/` uses `AllowAny` (allows unauthenticated requests to call Gemini proxy). | Keep `AllowAny` only if guest preview is required; otherwise add rate limiting (`AnonRateThrottle`) or `IsAuthenticated`. |
| **AUD-005** | **Medium** | Android Play Store | `ApiClient.BASE_URL` currently points to local LAN IP (`http://10.206.60.69:8000/api/`). | Update to live HTTPS Render URL (`https://<app>.onrender.com/api/`) before generating release AAB. |
| **AUD-006** | **Low** | Play Store Payments | Subscription screen launches direct personal UPI intent (`asskrvsdhana1215@oksbi`). | Google Play Store requires **Google Play Billing** for digital subscriptions in public release builds. |
| **AUD-007** | **Low** | Play Store Compliance | `MANAGE_EXTERNAL_STORAGE` is NOT requested (good — compliant!). `POST_NOTIFICATIONS` is requested with runtime check in `MainActivity`. | Ensure Privacy Policy URL & Account Deletion page are linked in Play Console Data Safety form. |
| **AUD-008** | **Low** | CI/CD Environment | Local agent sandbox blocks `run_command` (`Access is denied..`), so live test execution & Excel generation must run in your local PowerShell or GitHub Actions. | Run `python testing/run_all.py` locally or push to `main` to execute all 4 GitHub Actions workflows. |
