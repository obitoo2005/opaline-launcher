# Opaline

**Home, in glass.** Opaline is a glass-first Android home screen: a squircle app grid, a floating glass dock, a searchable app drawer, a mirrored notification feed, and a Control Center, all layered over your real wallpaper.

Opaline is a normal, unrooted app. It asks for no accessibility service, no overlay permission, and no root.

[**Download the latest APK**](../../releases/latest) - built entirely in GitHub Actions, no local build required.

## Features

- **Glass over your real wallpaper.** The launcher window is transparent so the system wallpaper (static or live) shows through on every Android version. Glass cards layer a frosted wash, accent opal bloom, top gloss and a 1dp luminous rim over it. Opening the drawer, notifications, Control Center, Settings or an app menu blurs the home behind the sheet on Android 12+.
- **Wallpaper-aware palette.** Wallpaper colors from `WallpaperManager.getWallpaperColors` pick light or dark ink and derive a matching accent, so text, controls and status-bar icons stay readable. No wallpaper permission is needed; the wallpaper bitmap is never read.
- **Home screen.** Clock and date glass card, battery pill, swipeable pages of squircle-masked icons, page dots, glass dock for up to four apps, and a search pill.
- **Gestures.** Swipe up for the app drawer, swipe down on the left/center for notifications, swipe down on the right edge for Control Center.
- **App drawer.** Live search, grid layout, and an Opaline settings shortcut. Long-press any app for quick actions.
- **App menu.** Long-press any icon to Open, Pin/Unpin it in the dock, or jump to App info.
- **Notification center.** Opaline's own `NotificationListenerService` mirrors alerts into a frosted feed. Tap a card to open the app, dismiss one card, or Clear all. Notification access is optional; without it the home still works.
- **Control Center.** Wi-Fi, Bluetooth, Do Not Disturb, Flashlight, a brightness slider, and an auto-rotate toggle. Where Android requires a system grant (Write Settings or DND access) Opaline shows the exact button to grant it, and the brightness slider still previews on the window immediately.
- **Settings.** Glass quality (Full / Lite / Solid), app labels, 4 or 5 columns, icon shape (Squircle / Circle / Soft), wallpaper calm slider, dock reset, permission status, and about links.
- **Onboarding.** Friendly request to become the default launcher (via the Home role on Android 10+) with a preview option.

## Install

1. Open the [Releases](../../releases/latest) page and download `Opaline-v<version>-release.apk` (or the debug APK), or grab the artifact from a successful **Android CI** run under [Actions](../../actions).
2. Sideload the APK and open it.
3. Tap **Make Opaline your home** and accept the Home prompt, or set it later under *Settings -> Apps -> Default apps -> Home app*.
4. Optional: enable **Notification access** for Opaline from the prompt in onboarding, Settings, or the Notification Center so alerts can appear in the glass feed.

Requires Android 8.0 (API 26) or newer. Full and Lite glass use `RenderEffect` blur and need Android 12+; on Android 8.0-11 Opaline automatically uses opaque frosted surfaces instead.

## First steps inside Opaline

- Tap **Search apps** or swipe up to open the drawer.
- Swipe down on the home grid to open notifications; swipe down from the right side for Control Center.
- Tap the battery pill or bell in the header for Control Center / Notifications.
- Long-press any app to pin it in the dock (up to 4).
- In the drawer, tap the gear for settings: glass quality, icon shape, grid density, wallpaper calm, permissions, and links.
- Press Back to leave any sheet.

## Permissions and why

| Permission | Needed for | Notes |
| --- | --- | --- |
| Home role / intent filter | Being the home screen | Requested from onboarding or system settings. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (service-level) | Notification feed | Optional. Enabled by the user in Notification access settings. |
| `CAMERA` | Flashlight tile | Requested lazily the first time you toggle the flashlight; grants no camera access by itself. |
| `ACCESS_NOTIFICATION_POLICY` | Do Not Disturb tile | User grants DND access from system settings. |
| `WRITE_SETTINGS` | Brightness and auto-rotate | User grants it from system settings; brightness previews on the window without it. |

Opaline does not use `QUERY_ALL_PACKAGES`: launcher apps are discovered through a `<queries>` entry for MAIN/LAUNCHER intents. It also does not request storage permissions, because the wallpaper is displayed by the system behind the transparent window instead of being read as a bitmap.

## Build and release pipeline

All compilation, tests, and packaging run on GitHub Actions (`.github/workflows/android.yml`):

1. `./gradlew :app:testDebugUnitTest :app:assembleDebug` runs pure JVM unit tests for the dock/paging logic and glass-quality selection, then builds the debug APK.
2. `./gradlew :app:assembleRelease` builds a minified release APK.
3. APKs are collected into `dist/` and uploaded as workflow artifacts.
4. Pushing a tag like `v1.0.1` also creates or updates a GitHub Release with both APKs attached.

### Optional release signing

By default the release APK is signed with the CI debug key so every artifact stays installable. For a stable update signature, add these repository secrets:

- `OPALINE_KEYSTORE_BASE64` - base64 of your JKS/PKCS12 keystore
- `OPALINE_KEYSTORE_PASSWORD`
- `OPALINE_KEY_ALIAS`
- `OPALINE_KEY_PASSWORD`

The workflow decodes the keystore into `$RUNNER_TEMP` and passes its path to Gradle through `OPALINE_KEYSTORE_FILE`.

### Toolchain

- Kotlin 2.0.21, Compose compiler plugin 2.0.21, Jetpack Compose BOM 2024.12.01
- Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17
- compileSdk / targetSdk 35, minSdk 26

## Project structure

```
app/src/main/java/com/opaline/launcher/
  MainActivity.kt              # singleTask HOME/LAUNCHER entry point over the real wallpaper
  LauncherViewModel.kt         # prefs, apps, dock, overlay state
  data/
    PrefsStore.kt              # DataStore preferences
    AppRepository.kt           # installed apps + DockLogic adapters
    DockEngine.kt              # pure dock and paging logic
  notifications/NotifStore.kt  # NotificationListenerService + store
  system/SystemHelpers.kt      # role, panels, torch, brightness, rotation
  ui/
    OpalineRoot.kt             # theme, overlay host, home blur, back handling
    HomeScreen.kt              # header, pager grid, dock, gestures
    DrawerSheet.kt             # searchable app grid
    NotificationSheet.kt       # glass notification feed
    ControlCenterSheet.kt      # tiles, brightness, rotation
    SettingsSheet.kt           # preferences and permissions
    Onboarding.kt              # first-run home role request
    AppMenu.kt                 # long-press app actions
    Wallpaper.kt               # wallpaper color watcher (no bitmap reads)
    AppIcon.kt                 # icon tile and icon rendering
    Common.kt                  # sheet scaffold, logo, clock helpers
    SystemState.kt             # battery snapshot
    theme/Theme.kt             # wallpaper-derived palette + Outfit typography
    glass/
      Glass.kt                 # GlassSurface, glass wash, squircle shape
      GlassQuality.kt          # picks Full / Lite / Solid per Android version
      GlassControls.kt         # glass buttons, toggle, slider, segments
```

## Design notes and limitations

- Opaline is a launcher, not a full OS reskin: system settings, the recents screen, lock screen, and notification shade belong to Android/OEM. Opaline provides its own mirrored notification feed and Control Center panel inside the launcher.
- The wallpaper bitmap is intentionally never read: Android 12 requires storage permission for it and Android 13+ blocks it. The real wallpaper stays behind the transparent window, and only its colors are queried for the palette.
- Open sheets blur the home content above the wallpaper on Android 12+ (`RenderEffect`). The wallpaper itself stays crisp behind the frosted tint, because its pixels are not available to third-party apps.
- Wi-Fi and Bluetooth tiles open the relevant system panel/settings; toggling radios directly is restricted on modern Android.
- Do Not Disturb, brightness, and auto-rotate require user-granted system access; Opaline guides you to the right settings screen and degrades gracefully.
- Notification access is optional; the notification feed stays empty until access is granted and notifications arrive.
- Built and tested automatically on CI; visual behavior can vary by OEM launcher restrictions.

## License

MIT - see [LICENSE](LICENSE). Bundles the Outfit typeface under the SIL Open Font License (see `app/src/main/assets/licenses/OFL-Outfit.txt`).
