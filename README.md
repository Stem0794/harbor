> [!IMPORTANT]
> **Project on hold**
>
> Harbor is no longer actively maintained. Issues and pull requests remain open, and community contributions are welcome. There is no timeline for a new release.

<p align="center">
  <img src="docs/branding/harbor-banner.jpg" alt="Harbor — Private Android work spaces" width="100%" />
</p>

<p align="center">
  <a href="https://f-droid.org/packages/com.monstera.harbor/"><img alt="F-Droid" src="https://img.shields.io/badge/F--Droid-Get%20Harbor-1976D2?logo=fdroid" /></a>
  <a href="https://github.com/Stem0794/harbor/releases/latest"><img alt="GitHub release" src="https://img.shields.io/github/v/release/Stem0794/harbor?include_prereleases&label=GitHub" /></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" />
  <a href="LICENSE"><img alt="Apache License 2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue" /></a>
</p>

<p align="center">
  <a href="https://stem0794.github.io/harbor/"><strong>Website</strong></a>
  ·
  <a href="https://f-droid.org/packages/com.monstera.harbor/"><strong>Install from F-Droid</strong></a>
  ·
  <a href="https://github.com/Stem0794/harbor/releases/latest">GitHub Releases</a>
</p>

Harbor is a free and open-source Android work-profile manager. It creates an isolated Work space where apps keep separate data from the Personal side of the phone.

Harbor does **not** require Google Play services, root, an account, analytics, advertising, or the `INTERNET` permission for its core features.

> **Harbor is alpha software.** Use it for testing and non-critical data while device compatibility is still being expanded.

## Screenshots

<p align="center">
  <img src="docs/screenshots/harbor-personal-samsung-api36.png" alt="Harbor Personal privacy dashboard" width="45%" />
  <img src="docs/screenshots/harbor-work-current.webp" alt="Harbor Work app manager" width="45%" />
</p>

<p align="center"><sub>Harbor Personal and Work interfaces.</sub></p>

## Why Harbor

Harbor is designed to keep its normal Work-profile path local and based on Android's supported APIs.

| | Harbor |
|---|---|
| Internet permission | No |
| Analytics or telemetry | No |
| Advertising | No |
| Account required | No |
| Google Play services required | No |
| Root required | No |
| Shizuku required for core features | No |
| Core management API | Android `DevicePolicyManager` |

## Core features

- Create a standard Android work profile.
- Show and search apps installed inside Work.
- Launch apps and open Android app details.
- Freeze and unfreeze eligible apps.
- Perform batch app-management actions.
- Use Android's confirmation flow for uninstall.
- Create launcher shortcuts for Work apps.
- Send selected files from Personal to Work.
- Send a single Personal APK into Work and open Android's confirmation-based installer.
- On Android 11+, manage each Work app's eligibility for Android's cross-profile connection flow while leaving final consent to Android.
- Allow a Work app's widgets on the Personal launcher, per app and off by default (Android 11+).

Shizuku is **not required** for these normal Work-profile features.

## Optional advanced tools

Shizuku can be enabled separately for advanced functionality, including:

- Local diagnostics.
- Package cloning.
- Android-user discovery.
- Secondary-user creation where supported.
- Harbor installation for those users.
- User switching.
- Experimental additional workspaces.

Additional workspaces depend on Android and OEM support. Harbor intentionally does not provide destructive full-user deletion.

## How Harbor works

Android work profiles are separate spaces managed by the operating system. Apps inside Work have their own app data and appear with Android's work badge.

```text
Your phone
├── Personal
│   ├── Harbor
│   └── Personal apps
│
└── Work
    ├── Harbor (profile owner)
    └── Isolated Work apps
```

Harbor uses Android's supported `DevicePolicyManager` APIs. The Harbor copy inside Work becomes the profile owner and performs management actions locally. Harbor respects Android's one-managed-profile-per-parent-user model rather than trying to bypass it.

## Install

### F-Droid

[**Install Harbor from F-Droid**](https://f-droid.org/packages/com.monstera.harbor/)

F-Droid is the recommended installation source.

Harbor's F-Droid recipe is configured for reproducible upstream-signed APKs. F-Droid independently rebuilds each tagged release and publishes Harbor's developer-signed APK only when that rebuild matches the upstream release artifact.

### GitHub Releases

Alpha APKs are also available from [GitHub Releases](https://github.com/Stem0794/harbor/releases/latest).

> **Signing note:** for releases that F-Droid successfully reproduces and publishes through the configured upstream-signed flow, the GitHub and F-Droid APKs use the same Harbor signing identity. If F-Droid cannot reproduce a release, that version is skipped rather than published with a separate F-Droid signing key.

## Create your Work space

1. Install and open Harbor on the Personal side.
2. Tap **Create Work space**.
3. Follow Android's Work-profile setup screens.
4. Open the work-badged Harbor app.
5. Manage apps inside Work from there.

## Personal to Work file sharing

Harbor supports sending files **from Personal to Work**. Regular files and multi-file shares are copied into:

```text
Downloads/Harbor
```

inside Work. When you share one APK, Harbor instead uses a private temporary copy and opens Android’s work-profile installer. Android still requires the usual consent and final confirmation. Harbor removes that copy after Android reports success. If the device does not report success, the copy can be retried and stays in app cache, not Downloads. The Personal original is never deleted. Harbor does not provide a Work-to-Personal export flow.

## Current limitations

Harbor is still alpha software, and some behavior remains device-dependent.

- Work-profile provisioning and device-policy behavior can differ by manufacturer.
- Additional Shizuku workspaces are experimental.
- Some launcher behavior remains device-dependent.
- Harbor supports Personal-to-Work file transfer, not Work-to-Personal export.
- Android generally permits one managed profile per parent user.
- Per-app cross-profile access requires Android 11 or newer and only controls app eligibility; Android still owns the final connection-consent flow.

See [Compatibility](docs/COMPATIBILITY.md) for tested configurations and device-specific limitations.

## Compatibility

Harbor targets Android 10 through Android 16 (API 29-36).

### Help test Harbor on more devices

Harbor needs real-device testing across more Android versions and manufacturers before it can move beyond alpha. If you have an untested device, compatibility reports are useful even when everything works correctly.

Testing is especially useful on:

- Google Pixel running Android 16.
- A physical encrypted Android 10 device.
- Xiaomi / HyperOS.
- Oppo, Realme, or Vivo devices.
- OnePlus devices.
- LineageOS or another GMS-free Android build.
- Any other manufacturer or Android version not listed below.

Please test the normal Harbor flow where possible: Work-profile provisioning, opening the Work Harbor instance, app listing, freeze/unfreeze, uninstall, launcher shortcuts, Personal-to-Work file sharing, reboot, and Harbor updates.

[**Open a device compatibility report**](https://github.com/Stem0794/harbor/issues/new) and include your device model, manufacturer, Android version, Harbor version, and what worked or failed. Do not include personal data or sensitive app information.

For the detailed test matrix, see [Compatibility](docs/COMPATIBILITY.md).

### Physical devices tested

- Samsung Galaxy S24

The OnePlus 13 remains planned secondary coverage and has not been tested yet.

See [Compatibility](docs/COMPATIBILITY.md) for emulator results, feature-specific user reports, and device-specific limitations.

## Privacy and security

Harbor is designed to work locally:

- No `INTERNET` permission.
- No analytics or telemetry.
- No advertising.
- No account system.
- No Firebase or Google Play services dependency.
- No remote configuration.
- App and user diagnostics stay on the device.

Harbor declares `QUERY_ALL_PACKAGES` because its local Work app catalog needs to enumerate installed applications. This permission does not grant access to another app's private data, Internet access, or arbitrary cross-user access.

For the security model and design boundaries, see [Privacy](docs/PRIVACY.md), [Threat model](docs/THREAT_MODEL.md), and [Architecture](docs/ARCHITECTURE.md).

## FAQ

### Does Harbor require root?

No.

### Does Harbor require Shizuku?

No. Shizuku is optional and only used for advanced functionality.

### Can Harbor create multiple Work profiles without root?

Harbor provisions the standard Android Work profile. It does not offer a portable way to create several Work profiles under one Android user for multiple clones of the same app. The stock Android configuration allows one managed profile per parent user, and the manufacturer can change what its device supports. The optional experimental full-user workspaces are different from additional Work profiles and should not be read as a compatibility guarantee. An existing Work profile managed by another app is not automatically transferred to Harbor.

### Why does Work list only a few apps, and why is Freeze unavailable for some?

Work Harbor lists apps installed in Work. Android keeps Personal and Work apps and data separate. A newly provisioned Work profile can contain only the applications Android or the device maker preinstalled there. Some system components are hidden from the list; Harbor also deliberately does not freeze system apps. Open the work-badged copy of Harbor and install or import an ordinary app into Work to check the normal freeze flow. A system notification, such as a Xiaomi Service Framework notice, is not by itself proof of a Harbor issue. If it persists, share the phone model, OS build, Harbor version and the exact message with any personal details removed.

### Does Harbor require Google Play services?

No.

### Does Harbor access the Internet?

The core app does not declare the `INTERNET` permission.

### Can Harbor send files from Work back to Personal?

No. Harbor currently provides Personal-to-Work file transfer only.

### How do I let an app such as microG connect across Personal and Work?

On Android 11+, open Harbor inside the Work profile, open the app's action sheet, and enable its cross-profile access control. Harbor adds that package to Android's profile-owner eligibility allowlist without removing unrelated entries. Return to the app and complete Android's own connection-consent flow. Android 10 does not provide this public DPC API.

### Can I switch directly between a GitHub APK and the F-Droid build?

For versions published through F-Droid's reproducible upstream-signed flow, the APKs use the same signing identity, so signature compatibility permits normal in-place updates between those sources subject to Android's version rules. A release that F-Droid cannot reproduce is not published there.

## For developers

### Requirements

- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0

### Build and verify

```shell
./gradlew testDebugUnitTest lintDebug assembleRelease
./gradlew generateSbom
```

Debug builds use `com.monstera.harbor.debug`. Production identity is `com.monstera.harbor`, with DPC receiver `com.monstera.harbor.admin.HarborDeviceAdminReceiver`.

### Project structure

```text
app/                    Compose UI, DPC receiver, manifests
core/policy/            Public DevicePolicyManager facade
core/data/              Local app catalog and preferences
core/topology/          Users, profiles, ownership, capabilities
privileged/shizuku/     Isolated Shizuku backend
feature/advanced/       Shizuku and multiple-user UI
fastlane/metadata/      F-Droid listing metadata, changelogs, and images
docs/                   Architecture, privacy, threat model, release guidance
```

Before contributing, read [Architecture](docs/ARCHITECTURE.md), [Threat model](docs/THREAT_MODEL.md), [Compatibility](docs/COMPATIBILITY.md), [Dependencies](docs/DEPENDENCIES.md), and [Releasing](docs/RELEASING.md).

## License

Apache License 2.0.

Harbor is behaviorally inspired by Island, but it is a clean implementation with its own application identity and public-API-first architecture.
