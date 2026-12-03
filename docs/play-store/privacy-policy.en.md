# Privacy Policy — YourRefri

**Last updated:** 2026-12-01  
**App:** YourRefri (`com.loitu.yourrefri`)  
**Contact:** yamihoshi15@gmail.com

YourRefri is a local-first family kitchen assistant that helps you track fridge ingredients, prioritize items to use soon, and get daily meal suggestions. We respect your privacy and minimize data collection to what is strictly necessary for reliability and optional features.

## 1. Data Stored Locally on Your Device
The following data is stored solely on your device in a local SQLite database and is **not** synced to any user account server:
- Pantry inventory, quantities, storage compartments, and estimated shelf-life dates.
- Custom family recipes, favorite recipes, cooking history, and weekly meal plans.
- App preferences (dietary filters, reminder schedules, light/dark theme).
- Manual JSON backup files exported by you to a location of your choice.

YourRefri **does not require an account** and **does not use the Advertising ID (`AD_ID`)**.

## 2. Optional Network Features & Third-Party Services
In production builds configured with Firebase and optional network features:
- **Voice Input (`RECORD_AUDIO`):** When you tap the microphone button to speak ingredient names, YourRefri prioritizes on-device speech recognition (Android 13+). If an offline Vietnamese pack is unavailable and Firebase AI Logic is configured, the short audio clip is transmitted over HTTPS to Google Firebase AI Logic (Gemini API) to transcribe ingredient names. Processing and retention by Google are governed by the applicable Firebase / Gemini API terms for this app's configured tier. You can decline microphone permission at any time and use touch or keyboard input instead.
- **Receipt / Grocery Photos (optional):** Only when you tap "Quét ảnh" (Scan photo) and take or pick a photo of a receipt or grocery basket, the photo is downscaled and sent transiently to Firebase AI Logic (Gemini) to read the food names. Photos are never stored on our servers; you can always select items with the touch grid instead.
- **Public Weather (`INTERNET`):** YourRefri may fetch public weather data from Open-Meteo to contextualize meal suggestions. Standard network requests include your connection IP address; the app does not request precise GPS location.
- **Approximate Location for Nearby Dining (`ACCESS_COARSE_LOCATION`, optional):** Only when you tap "Đi ăn ngoài" (Eat out) and grant permission, the app reads your device's last known approximate location (GPS is not turned on) and sends the coordinates to a Cloudflare Worker, which queries OpenStreetMap and OpenRouter to find nearby restaurants. The location is never stored on your device or on our servers. If you decline the permission, the app searches by the city or area you selected.
- **Diagnostics & App Integrity (Firebase Crashlytics, Firebase Performance, Firebase Analytics, Firebase Remote Config, Play Integrity App Check):** Used to detect crashes, monitor app stability, protect AI requests from abuse, and deliver safe remote configuration. Advertising ID collection is explicitly disabled (`google_analytics_adid_collection_enabled = false`) and `com.google.android.gms.permission.AD_ID` is removed from the merged manifest.

## 3. Permissions Used
- **Microphone (`RECORD_AUDIO`):** Used only when you actively initiate voice ingredient entry.
- **Notifications (`POST_NOTIFICATIONS`) & Boot Completed (`RECEIVE_BOOT_COMPLETED`):** Used only to deliver at most one daily local reminder about items to use soon or weekly shopping, and to reschedule that reminder after device reboot.
- **Internet (`INTERNET`):** Used for public weather lookup, fallback cloud voice transcription, and crash/performance diagnostics when Firebase is enabled.

## 4. Data Retention & Your Controls
- You can edit or delete your local pantry data at any time inside the app or by clearing app storage in Android Settings.
- Automatic Android cloud backup is disabled (`android:allowBackup="false"`); you stay in control via manual JSON export/import.

## 5. Target Audience
YourRefri is intended for adults (18+, parents and household cooks) and is not directed to children under 13.

## 6. Changes to This Policy
We may update this Privacy Policy from time to time. Changes will be reflected by updating the "Last updated" date above.
