# Smart Flirt AI

Smart Flirt AI is an Android floating conversation assistant powered exclusively by **Agnes AI** (`agnes-3.0-flash`) through a Python **Django REST Framework** backend so API keys are never exposed inside the Android APK.

## Architecture

- **Android App (`/app`)**: Native Kotlin + Jetpack Compose + Material 3 + Room (SQLite) + Retrofit/OkHttp + `WindowManager` Foreground Service (`specialUse`).
- **Django Backend (`/django_backend`)**: Django 5 + Django REST Framework + `httpx` client targeting `https://apihub.agnes-ai.com/v1`.

## 1. Django Backend Setup (Agnes AI Only)

```bash
cd django_backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Edit `django_backend/.env`:

```env
DJANGO_SECRET_KEY=your-long-random-secret
DJANGO_DEBUG=True
DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1,10.0.2.2
AGNES_API_KEY=your_real_agnes_api_key
AGNES_BASE_URL=https://apihub.agnes-ai.com/v1
AGNES_MODEL_ID=agnes-3.0-flash
```

Run locally for Android Emulator (`10.0.2.2:8000` maps to host `127.0.0.1:8000`):

```bash
python manage.py runserver 0.0.0.0:8000
```

Verify Agnes AI model availability before production:

```bash
curl "http://127.0.0.1:8000/api/v1/health/?model_id=agnes-3.0-flash"
```

## 2. Building the Android APK (Android Studio / Gradle)

### Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Release APK
Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in your CI/environment, then run:
```bash
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

## 3. Permissions & Testing Guide (Android 13–17)

1. Install and open **Smart Flirt**.
2. Open the **Permissions** tab and grant **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`) and **Notifications** (`POST_NOTIFICATIONS` on Android 13+).
3. Open **Settings** to confirm the Django Backend URL (`http://10.0.2.2:8000` on emulator, or your `https://` backend URL on a physical phone) and tap **Verify Model**.
4. Tap **Launch Floating Bubble** on the Assistant screen.
5. Open WhatsApp, Instagram, Facebook, or Telegram, copy a message, tap the floating bubble, and tap **PASTE & GENERATE** to receive one reply, copy it, and send manually.
