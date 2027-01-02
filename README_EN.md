# Short Video Focus (Android)

[Русский](README.md) | [English](README_EN.md)

Two minimalist Android apps (**TikTok Focus** and **YouTube Focus**) designed to help fight short-form video addiction (doomscrolling). They remove endless recommendation feeds while keeping the useful parts of both apps intact — direct messages with friends and regular long-form videos.

> **Note:** This project was vibe-coded with AI assistance for personal use and is shared "as is". No guarantees, warranty, or active support are provided — use at your own risk.

## Who This Is For

Anyone who wants to stop falling into endless TikTok and YouTube Shorts feeds without uninstalling the apps or losing DMs, streaks, and regular YouTube videos, search, and subscriptions.

---

## Features

| Property | TikTok Focus | YouTube Focus |
|---|---|---|
| **APK File** | `TikTokFocus-v1.2.apk` | `YouTubeFocus-v1.1.apk` |
| **Package Name** | `com.local.tiktokfocus` | `com.local.youtubefocus` |
| **Version** | `1.2` | `1.1` |
| **Size** | ~29 KB | ~25 KB |
| **Target Packages** | `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.zhiliaoapp.musically.go` | `com.google.android.youtube`, `app.revanced.android.youtube` |
| **UI Languages** | Russian, English | Any language |

### TikTok Focus
- Whenever you open the Home feed (For You / Following) or — optionally — the Friends tab, the screen is instantly covered with a dark overlay and automatically redirected to the Inbox tab.
- Direct messages, streaks, and videos sent by friends in DMs remain completely accessible.
- Includes a settings screen with live service health check (detects if the system killed the service) and toggles:
  - enable/disable feed blocking;
  - enable/disable Friends tab blocking;
  - optional "Silent notification (enhanced MIUI protection)" (OFF by default) + 1-tap "App notification settings" button.
- Detects tabs in Russian and English interfaces (`Главная` / `Home`, `Рекомендации` / `For You`, `Подписки` / `Following`, `Друзья` / `Friends`, `Входящие` / `Inbox`).

### YouTube Focus
- Blocks YouTube Shorts — both when tapping the bottom Shorts tab and when opening fullscreen Shorts from the Home feed or search results.
- Instantly covers the screen with an overlay and automatically returns to Home (or performs Back for fullscreen Shorts).
- Regular long-form videos, search, channels, playlists, and subscriptions work without restrictions.
- Includes a settings screen with live service health check, an on/off toggle, and optional "Silent notification (enhanced MIUI protection)" (OFF by default).
- Refreshed classic YouTube-style adaptive launcher icon (white background, red Play badge).
- Works with any interface language by detecting Shorts through internal player `resource-id` values (`reel_recycler`, `reel_watch_`, `reel_player_`, `reel_dyn_`, `shorts_player`, `shorts_container`) and the bottom `Shorts` tab.

---

## Privacy & Security

- **No network access:** `AndroidManifest` does **not** declare the `INTERNET` permission — the apps are physically unable to send data online.
- **Minimal battery impact (~0%):** no background timers, loops, or wakelocks. When TikTok/YouTube are not open, the service sleeps in memory.
- **No intrusive permissions or locks:** no `SYSTEM_ALERT_WINDOW`, no `Device Admin`, no hidden launcher icons, and no Android Settings lock. `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` are only activated if the user manually enables the optional MIUI keep-alive toggle. You can disable or uninstall either app normally at any time.
- **Strictly scoped package monitoring:** each accessibility service is restricted in XML (`android:packageNames`) strictly to the TikTok and YouTube packages listed above.
- **No APK patching or tampering:** works on top of the official apps via standard Android APIs: `AccessibilityService` + system `TYPE_ACCESSIBILITY_OVERLAY`.
- **Pure, dependency-free Java:** built from scratch (`minSdk 26` / Android 8.0, `targetSdk 34` / Android 14) with no third-party libraries and no native `.so` files — compatible with any CPU architecture (`arm64`, `armv7`, `x86`).
- Both apps include minimalist vector `adaptive-icon` launcher icons.

---

## Compatibility

| Status | Devices & Versions |
|---|---|
| **Confirmed / Tested** | **Xiaomi Mi 10T / Mi 10T Pro** (model `M2007J3SY`, codename `apollo`, EEA), Android 12 (MIUI) — official TikTok (`com.zhiliaoapp.musically`) and YouTube (`com.google.android.youtube` v21.51.370). |
| **Expected (Untested)** | Any smartphone running Android 8.0 – Android 15 (Xiaomi / Redmi / Poco on MIUI & HyperOS, including Redmi 14C; Samsung One UI; Google Pixel; Realme / OPPO / OnePlus; Honor / Huawei with TikTok/YouTube installed). |
| **Not Supported** | iPhone / iPad (iOS); Android below 8.0; Chinese Douyin or third-party mods with altered package names not listed in `android:packageNames`. |

> Tested on another device? Please **open an Issue** with your phone model, Android/UI version, and TikTok/YouTube version so we can expand the tested devices list.

---

## Installation & Setup

1. Download `TikTokFocus-v1.2.apk` and/or `YouTubeFocus-v1.1.apk` from the **Releases** page.
2. Install the APK (allow installation from unknown sources for your browser or file manager if prompted).
3. Open **TikTok Focus** or **YouTube Focus** to check the accessibility service status.
4. Go to **Settings → Accessibility → Downloaded apps** (the menu label may vary by manufacturer), select the app, and toggle it on.
   - *If the toggle is grayed out on Android 13 / 14 / 15, see Troubleshooting below.*
5. Return to the app, confirm the service status is active, and adjust your toggles.

---

## Troubleshooting

### 1. Android 13 / 14 / 15: Accessibility Toggle Is Blocked (Restricted Setting)
For sideloaded APKs, Android restricts accessibility access by default:

1. Open **Settings → Apps → [TikTok Focus or YouTube Focus]**.
2. Tap the three-dot menu (**⋮**) in the top-right corner (on some skins such as Xiaomi / Redmi / HyperOS, this option may appear at the bottom of the screen).
3. Select **Allow restricted settings** and confirm with your PIN, pattern, or fingerprint.
4. Go back to **Accessibility** and enable the service.

This applies to Xiaomi / Redmi (HyperOS / MIUI), Samsung One UI, Google Pixel, and other Android 13–15 devices.

### 2. Background Service Stops After Clearing Recents (MIUI / HyperOS)
Both apps include built-in protection against accidental `SwipeUpClean` kills (`excludeFromRecents` + `stopWithTask="false"`). If your ROM still kills the service when tapping "Clear All" (`✕`):

1. Open **TikTok Focus** / **YouTube Focus** and turn on **"Silent notification (enhanced MIUI protection)"** (OFF by default).
2. Tap **"App notification settings"** right below the toggle and disable notifications for the app — **background protection stays active while the notification disappears**.
3. Also remove battery optimization restrictions for **TikTok Focus** / **YouTube Focus**:

- **Xiaomi (MIUI / HyperOS):** **Settings → Apps → [App] → Battery / Battery saver** → select **No restrictions**.
- **Huawei (EMUI):** **Settings → Battery → App launch**: disable automatic management for the app and enable **Auto-launch**, **Secondary launch**, and **Run in background** under **Manage manually**.
- **Realme / OPPO / OnePlus:** **Settings → Apps → App management → [App] → Battery usage** → allow background activity / select **No restrictions** (or **Don't optimize**).

### 3. TikTok Focus Does Not Detect Your Interface Language
**TikTok Focus** currently recognizes tab labels in **Russian and English** (`Главная` / `Home`, `Рекомендации` / `For You`, `Подписки` / `Following`, `Друзья` / `Friends`, `Входящие` / `Inbox`).

If you use TikTok in another language, please open an **Issue** with the language name and exact tab labels so they can be added. (**YouTube Focus** is language-independent.)

---

## Disclaimer

This is an unofficial, independent open-source project. It is not affiliated with, endorsed by, or sponsored by **TikTok / ByteDance** or **YouTube / Google**. All trademarks belong to their respective owners.

These apps were vibe-coded with AI assistance for personal use and tested only on the author's device. The author does not provide active support, guarantees compatibility on other phones or future TikTok/YouTube updates, or take responsibility for bugs or issues. Feel free to share compatibility reports in Issues for other users, but please do not expect guaranteed responses or fixes.

Provided "AS IS" without warranty of any kind under the [MIT License](LICENSE).

## License

Licensed under the [MIT License](LICENSE).
