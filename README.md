# FitTrack (native Android)

A personal nutrition & fitness tracker written in **Kotlin + Jetpack Compose**.
All data is stored on-device (a JSON file in the app's private storage) — nothing
is sent anywhere except the two features you explicitly trigger (Gemini photo
analysis and the OpenFoodFacts barcode lookup).

- **App ID:** `com.surya.fittrack`
- **Stack:** Kotlin 2.0, Jetpack Compose (Material 3), ML Kit barcode scanning,
  OkHttp, kotlinx.serialization. AGP 8.5 / Gradle 8.9.

## Features
- Daily calorie ring + protein/carb/fat bars against your goals, by meal.
- Built-in Indian food database + your own custom foods.
- **Text / voice auto-log** — "2 roti, dal, chai" is parsed offline and summed.
  Voice uses Android's native speech recognizer.
- **Barcode** — on-device ML Kit decode, then OpenFoodFacts nutrition lookup.
- **Photo → Gemini** — capture a plate, Gemini estimates the dishes and macros;
  you confirm each before it is logged. Paste your own key under Goals → AI photo.
- Weight log with a trend chart, water counter.

## Build the APK on GitHub (no local SDK)
1. Create an **empty** private repo on GitHub.
2. `git init && git add . && git commit -m "FitTrack native" && git branch -M main`
3. `git remote add origin https://github.com/<you>/<repo>.git && git push -u origin main`
4. Open the repo's **Actions** tab → *Build FitTrack APK* runs automatically →
   download the `fittrack-debug-apk` artifact → `app-debug.apk`.

## Build locally
Open the folder in Android Studio (Koala+), let it sync, then
**Build > Build APK(s)**, or `./gradlew assembleDebug`.
Output: `app/build/outputs/apk/debug/app-debug.apk`.
