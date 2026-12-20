# Opaline

**Home, in glass.** Opaline is a glass-first Android home screen: a squircle app grid, a floating glass dock, a searchable app drawer, a mirror of your notifications, and a Control Center â€” all rendered over your real wallpaper with an AGSL refraction-and-blur pipeline.

Opaline is a normal, unrooted app. It asks for no accessibility service, no overlay permission, and no root.

[**Download the latest APK**](../../releases/latest) Â· Built entirely in GitHub Actions (no local build required).

## Features

- **Glass surfaces that use your wallpaper.** Each panel re-draws the wallpaper behind it through a 13-tap blur, then on Android 13+ an AGSL `RuntimeShader` lens bends and brightens the wallpaper near the edges. On Android 12 it falls back to `RenderEffect` blur; older devices and the Solid setting get opaque frosted surfaces. Nested surfaces layer tint and rim only, so a sheet blurs exactly once.
- **Wallpaper-aware palette.** The average wallpaper color chooses light or dark ink and derives a matching accent, so text and controls stay readable on bright and dark wallpapers.
- **Home screen.** Clock and date glass card, battery pill, swipeable pages of squircle-masked icons, page dots, glass dock for up to four apps, and a search pill.
- **Gestures.** Swipe up for the app drawer, swipe down on the left/center for notifications, swipe down on the right edge for Control Center.
- **App drawer.** Live search, grid layout, and an Opaline settings shortcut. Long-press any app for quick actions.
- **App menu.** Long-press any icon to Open, Pin/Unpin it in the dock, or jump to App info.
- **Notification center.** Opaline's own `NotificationListenerService` mirrors alerts into a translucent feed. Tap a card to open the app, dismiss one card, or Clear all. Notification access is optional; without it the home still works.
- **Control Center.** Wiâ€‘Fi, Bluetooth, Do Not Disturb, Flashlight, a brightness slider, and an auto-rotate toggle. Where Android requires a system grant (Write Settings or DND access) Opaline shows the exact button to grant it, and the brightness slider still previews on the window immediately.
- **Settings.** Glass quality (Full / Blur / Solid), app labels, 4 or 5 columns, icon shape (Squircle / Circle / Soft), wallpaper calm slider, dock reset, permission status, and about links.
- **Onboarding.** Friendly request to become the default launcher (via the Home role on Android 10+) with a preview option.

## Install

1. Open the [Actions](../../actions) tab, choose the latest successful **Android CI** run and download the `opaline-apks-â€¦` artifact, or grab an APK from [Releases](../../releases/latest).
2. Sideload `Opaline-â€¦-release.apk` (or the debug APK) and open it.
3. Tap **Make Opaline your home** and accept the Home prompt, or set it later under *Settings â†’ Apps â†’ Default apps â†’ Home app*.
4. Optional: enable **Notification access** for Opaline from the prompt in onboarding, Settings, or the Notification Center so alerts can appear in the glass feed.

Requires Android 8.0 (API 26) or newer. Full glass (lens refraction) requires Android 13+; blur requires Android 12+.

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

Opaline does not use `QUERY_ALL_PACKAGES`: launcher apps are discovered through a `<queries>` entry for MAIN/LAUNCHER intents.

## Build and release pipeline

All compilation, tests, and packaging run on GitHub Actions (`.github/workflows/android.yml`):

1. `./gradlew :app:testDebugUnitTest :app:assembleDebug` runs pure JVM unit tests for the dock/page logic and builds the debug APK.
2. `./gradlew :app:assembleRelease` builds a minified release APK.
3. APKs are collected into `dist/` and uploaded as workflow artifacts.
4. Pushing a tag like `v1.0.0` also creates or updates a GitHub Release with both APKs attached.

### Optional release signing

By default the release APK is signed with the CI debug key so every artifact stays installable. For a stable update signature, add these repository secrets:

- `OPALINE_KEYSTORE_BASE64` â€” base64 of your JKS/PKCS12 keystore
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
â”œâ”€â”€ MainActivity.kt              # singleTask HOME/LAUNCHER entry point
â”œâ”€â”€ LauncherViewModel.kt         # prefs, apps, dock, overlay state
â”œâ”€â”€ data/
â”‚   â”œâ”€â”€ PrefsStore.kt            # DataStore preferences
â”‚   â”œâ”€â”€ AppRepository.kt         # installed apps + DockLogic adapters
â”‚   â””â”€â”€ DockEngine.kt            # pure dock and paging logic
â”œâ”€â”€ notifications/NotifStore.kt  # NotificationListenerService + store
â”œâ”€â”€ system/SystemHelpers.kt      # role, panels, torch, brightness, rotation
â””â”€â”€ ui/
    â”œâ”€â”€ OpalineRoot.kt           # theme, locals, overlay host, back handling
    â”œâ”€â”€ HomeScreen.kt            # header, pager grid, dock, gestures
    â”œâ”€â”€ DrawerSheet.kt           # searchable app grid
    â”œâ”€â”€ NotificationSheet.kt     # glass notification feed
    â”œâ”€â”€ ControlCenterSheet.kt    # tiles, brightness, rotation
    â”œâ”€â”€ SettingsSheet.kt         # preferences and permissions
    â”œâ”€â”€ Onboarding.kt            # first-run home role request
    â”œâ”€â”€ AppMenu.kt               # long-press app actions
    â”œâ”€â”€ Wallpaper.kt             # wallpaper loading + cover-fit drawing
    â”œâ”€â”€ AppIcon.kt               # icon tile and icon rendering
    â”œâ”€â”€ Common.kt                # sheet scaffold, logo, clock helpers
    â”œâ”€â”€ SystemState.kt           # battery snapshot
    â”œâ”€â”€ theme/Theme.kt           # wallpaper-derived palette + Outfit typography
    â””â”€â”€ glass/
        â”œâ”€â”€ Glass.kt             # GlassSurface, AGSL shader, shapes
        â””â”€â”€ GlassControls.kt     # glass buttons, toggle, slider, segments
```

## Design notes and limitations

- Opaline is a launcher, not a full OS reskin: system settings, the recents screen, lock screen, and notification shade belong to Android/OEM. Opaline provides its own mirrored notification feed and Control Center panel inside the launcher.
- Wiâ€‘Fi and Bluetooth tiles open the relevant system panel/settings; toggling radios directly is restricted on modern Android.
- Do Not Disturb, brightness, and auto-rotate require user-granted system access; Opaline guides you to the right settings screen and degrades gracefully.
- The AGSL lens shader runs on Android 13+; check *Settings â†’ Glass* to switch between Full, Blur, and Solid at any time.
- Notification access is optional; the notification feed stays empty until access is granted and notifications arrive.
- Built and tested automatically on CI; visual behavior can vary by OEM launcher restrictions.

## License

MIT â€” see [LICENSE](LICENSE). Bundles the Outfit typeface under the SIL Open Font License (see `app/src/main/assets/licenses/OFL-Outfit.txt`).
