# Arthlete PWA (iOS Exercise & Rep-Counting Test App)

An iOS-ready Progressive Web App (PWA) for **Arthlete** focused purely on testing AI pose detection, repetition counting, isometric hold tracking, workout plans, calories, XP, and analytics — with zero login or onboarding gates.

## Features

- **Instant Launch**: Opens straight into the app (all workout data, plans, and XP saved locally on-device).
- **Real-Time AI Pose & Rep Detection**: Uses `@mediapipe/tasks-vision` (`PoseLandmarker`) in WebAssembly + WebGL/CPU with the 33-landmark KNN `PoseEmbedding`, `PoseClassifier`, `EMASmoothing`, and `RepetitionCounter`.
- **All 11 Exercises**: Push up, Lunge, Squat, Crunches, Jumping Jacks, Glute Bridge, Mountain Climbers, High Knees, Froggers, Cat-Cow, and Plank.
- **iOS Safari Optimizations**:
  - `playsInline`, `muted`, `autoPlay` camera stream with Front/Back camera switching.
  - Web Audio rep-counter beep & `SpeechSynthesis` cues unlocked on **Start Workout** tap.
  - Screen Wake Lock during active workouts (`navigator.wakeLock`).
  - Self-hosted MediaPipe WASM and `pose_landmarker_lite.task` in `public/mediapipe/`.

## Deploy on Vercel

Deploy this repository directly on Vercel (`npm run build` → `dist`), then open the HTTPS URL in **Safari** on your iPhone and tap **Share → Add to Home Screen**.
