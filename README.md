# طقس الجيزة — Giza Weather Widget

Home-screen weather widget app for Giza, Egypt. Kotlin + Jetpack Compose, Arabic RTL.

- **Home-screen widget (4×2):** current temperature, condition, today's high/low,
  rain chance, wind speed, and last-updated time — dark modern design.
- **Auto-refresh every hour** (WorkManager); tap the refresh icon on the widget
  to update immediately; tapping the widget opens the app.
- **Main app screen:** the same data larger, a refresh button, and a one-line
  outfit suggestion based on temperature, rain and wind.
- **Data:** Open-Meteo free API (no key). The last successful reading is cached
  on-device and shown with its time when offline.

No backend, no accounts, no ads. Network permission only.

Add the widget: long-press an empty spot on the home screen → Widgets →
طقس الجيزة.
