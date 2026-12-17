# AuraPill

An open-source, privacy-first Android 15+ notification pill and edge-lighting app built with Kotlin and Jetpack Compose.

## Features
- **Camera Cutout Pill**: Positioned directly below the front camera using `DisplayCutout` insets. Displays app icon and localized unread count (grouped across multiple apps). Auto-hides (2–10s), tap opens the source app, swipe dismisses.
- **Rounded-Corner Edge Lighting**: Hardware-accelerated animated glow matched to your device's exact `RoundedCorner` radii. Supports automatic dominant color extraction from app icons, custom swatches, speed, thickness, and duration.
- **Touch Pass-Through**: Edge glow sets `FLAG_NOT_TOUCHABLE` and enforces window opacity `<= min(0.8f, InputManager.maximumObscuringOpacityForTouch)` so Android 15 never blocks touches underneath.
- **Smart Suppression**: Per-app toggle, Do Not Disturb awareness, Quiet Hours (supports overnight schedules), fullscreen/immersive game suppression, and Battery Saver pause.
- **Bilingual & Themed**: Full English and Hindi (हिन्दी) UI powered by Android's native `LocaleManager`, with System/Light/Dark Material You themes.

## Strict Privacy & Security Architecture
- **Zero Network Access**: `android.permission.INTERNET` is explicitly stripped via `tools:node="remove"`.
- **Zero Content Inspection**: `AuraNotificationListenerService` never reads, stores, or logs `notification.extras`, titles, or message bodies. Only `packageName` and hashed notification keys and timestamps are kept in volatile memory (`NotificationStateStore`).
- **No AccessibilityService**: Uses `TYPE_APPLICATION_OVERLAY` via a dedicated `WindowContext`.
- **No Backups or Trackers**: `android:allowBackup="false"`, excluded data extraction rules, zero third-party SDKs, and `<queries>` limited strictly to launchable apps (no `QUERY_ALL_PACKAGES`).

## Cloud APK Build (GitHub Actions)
Push this repository to GitHub. The workflow `.github/workflows/build-apk.yml` automatically compiles `app-debug.apk`, verifies zero `INTERNET` permission via `aapt2`, and uploads `AuraPill-debug-apk` under the **Actions** tab.

## Android 15+ Platform Limitations
1. **Screen Off / Always-On Display (AOD)**: `TYPE_APPLICATION_OVERLAY` cannot render while the display is off or on SystemUI AOD.
2. **Secure Lock Screen (Keyguard)**: Android 12–15 blocks third-party overlay windows over the lock screen and sensitive system dialogs.
3. **Sideloaded APKs (Restricted Settings)**: Open **App Info → ⋮ → Allow restricted settings** before enabling Notification Access.
4. **OEM Background Killing**: Use the built-in OEM Battery Guide inside AuraPill to set **Unrestricted** battery usage and **Autostart**.

## License
Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
