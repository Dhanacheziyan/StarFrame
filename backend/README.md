# StarFrame Backend (Django REST Framework + MySQL)

## 1. Setup Virtual Environment (VS Code / Terminal)
```powershell
cd backend
python -m venv venv
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## 2. Configure MySQL & Environment Variables
1. Create a MySQL database:
   ```sql
   CREATE DATABASE starframe_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Copy `.env.example` to `.env` and fill in your `MYSQL_PASSWORD`, `DJANGO_SECRET_KEY`, and `CINEAI_API_KEY`.

## 3. Run Migrations & Create Admin Account
```powershell
python manage.py makemigrations api
python manage.py migrate
python manage.py createsuperuser
```

## 4. Start Server
```powershell
python manage.py runserver 0.0.0.0:8000
```
- From Android Emulator, use base URL: `http://10.0.2.2:8000/api/`
- From a physical phone on the same Wi-Fi, use: `http://<YOUR_PC_IP>:8000/api/`

## Key API Endpoints
- `POST /api/auth/register/` — Create account
- `POST /api/auth/login/` — JWT login (`access` & `refresh` tokens)
- `POST /api/auth/forgot-password/` — Password reset request
- `POST /api/auth/verify-email/` — Email verification resend/confirm
- `GET/PUT /api/preferences/` — Role, primary track & city
- `GET /api/crew/` — Recommended crew filtered by city
- `GET/POST /api/reels/` — Original user-uploaded reels & shot-lists
- `GET/POST /api/portfolio/` — Practical submissions & CineAI scores
- `GET /api/jobs/` — Casting callboard (`POST /api/jobs/<id>/apply/`)
- `GET /api/callsheets/` — Digital call sheets
- `GET/POST /api/credits/` & `PATCH /api/credits/<id>/` — Verified credits (Accept/Reject)
- `GET/POST /api/chat/` — Crew messages & Hire Inquiry cards
- `POST /api/cineai/` — CineAI chat & Scene-to-Shotlist generator
- `GET /api/admin/dashboard/` & `PATCH /api/admin/moderation/<id>/` — Admin analytics & moderation
