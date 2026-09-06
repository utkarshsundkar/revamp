# Arthlete — Backend Integration

This document describes how the Android client (`app/`) is wired to the Node.js / Express / MongoDB backend (`server/`).

## 1. Backend startup

```bash
cd server
cp .env.example .env      # then fill secrets
npm install
npm run dev               # nodemon, port 8000
```

Required `.env` keys (see `server/Readme.md`):

```
MONGODB_URL=...
PORT=8000
ACCESS_TOKEN_SECRET=...
ACCESS_TOKEN_EXPIRY=1d
REFRESH_TOKEN_SECRET=...
REFRESH_TOKEN_EXPIRY=10d
```

For an Android emulator the host machine is reachable at `10.0.2.2` — that is the default base URL baked into the client.

## 2. What's wired on Android

| Feature | Files |
|---|---|
| Networking / Retrofit / OkHttp | `network/RetrofitProvider.kt`, `network/Interceptors.kt`, `network/ApiConfig.kt` |
| Token storage (EncryptedSharedPreferences) | `network/AuthManager.kt` |
| API service interfaces (one per router) | `network/{Auth,User,Onboarding,Exercise,Diet,Diy,Lifestyle,Credit,Focus,Payment,Challenge,Xp}Api.kt` |
| DTOs (request / response bodies) | `network/dto/Dtos.kt` |
| Repositories | `repository/*.kt` |
| AuthViewModel + login / register / OTP / reset screens | `viewmodels/AuthViewModel.kt`, `views/activity/AuthActivity.kt`, `OtpActivity.kt`, `ResetPasswordActivity.kt` |
| Splash routing (logged in → Main, else → Auth) | `views/activity/SplashActivity.kt` |
| ProfileFragment: current-user, credits, premium, leaderboard, trial activation, logout | `views/fragment/ProfileFragment.kt`, `viewmodels/ProfileViewModel.kt` |
| Onboarding form: PUT to `/api/v2/onboarding/update` then `/complete` | `views/fragment/ProfileSetupFragment.kt`, `viewmodels/OnboardingFormViewModel.kt` |
| Cleartext for 10.0.2.2 | `res/xml/network_security_config.xml` |

## 3. Auth flow

1. App launches into `SplashActivity`.
2. `AuthManager.isLoggedIn` and a non-empty access token decide whether to go to `MainActivity` or `AuthActivity`.
3. `AuthActivity` exposes Login / Register tabs. Both call `/api/v2/users/login` and `/api/v2/users/register`. On success, `AuthManager.saveSession(...)` persists tokens (encrypted).
4. OTP login is at `OtpActivity` → `/api/v2/users/auth-mojo`.
5. All subsequent API calls go through `AuthInterceptor`, which adds `Authorization: Bearer <accessToken>`.
6. `ProfileFragment` has a **Log out** button that calls `/api/v2/users/logout` and clears the session.

## 4. Onboarding

`ProfileSetupFragment` posts the user's profile to `/api/v2/onboarding/update`, then calls `/api/v2/onboarding/complete`. It is reachable from the nav graph (id `profileSetupFragment`) — you can wire it into the post-login flow as needed.

## 5. Trial / Premium

`ProfileFragment` shows the user's current premium state (from `/api/v2/users/current-user`) and a **Activate 3-day trial** button that hits `/api/v2/users/activate-trial`. Full Razorpay / PayU / Dodo / Apple IAP flows are implemented on the backend but are out of scope for this Android pass — they require UI screens that don't yet exist. The `PaymentRepository` and `PaymentApi` are in place for them.

## 6. Adding new endpoints

1. Add a `data class` to `network/dto/Dtos.kt`.
2. Add the method to the appropriate `*Api.kt` interface.
3. Add a convenience wrapper to the matching `*Repository.kt`.
4. Inject the repo into a ViewModel and call it from a fragment.

## 7. Switching to production

Change `network/ApiConfig.kt` → `BASE_URL` to your deployed URL (e.g. `https://your-app.onrender.com/api/v2/`). Make sure `network_security_config.xml` is updated (or the cleartext flag removed) if you switch to HTTPS — HTTPS-only domains don't need a network security config.
