# طقس — Weather Widget

Home-screen weather widget app for any city. Kotlin + Jetpack Compose, Arabic RTL.

- **Multi-city:** pick your city from a built-in list of Egyptian cities
  (Cairo, Giza, Alexandria, Luxor, Aswan, Sharm El Sheikh, Hurghada, and
  more) or search any city worldwide via the Open-Meteo Geocoding API.
  The widget and the app follow the chosen city; Giza is the default.
- **Animated weather scene** in the app screen, changing with the current
  condition: rotating sun rays when clear, drifting clouds when cloudy,
  falling rain, falling snow, lightning flashes in thunderstorms, slow fog
  bands, and fast wind streaks when the wind is strong.
- **Home-screen widget (4×2):** current temperature, condition, today's
  high/low, rain chance, wind speed, and last-updated time — dark modern
  design. (RemoteViews cannot run continuous animation, so the widget's
  background tint and icon change with the condition instead; the full
  animation lives in the app.)
- **Auto-refresh every hour** (WorkManager); tap the refresh icon on the
  widget to update immediately; tapping the widget opens the app.
- **Main app screen:** the same data larger, a refresh button, and a
  one-line outfit suggestion based on temperature, rain and wind.
- **Data:** Open-Meteo free API (no key). The last successful reading is
  cached on-device and shown with its time when offline.

No backend, no accounts, no ads. Network permission only.

Add the widget: long-press an empty spot on the home screen → Widgets →
طقس.
