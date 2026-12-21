# Open issue triage for the Harbor beta

A fix in a branch is not a distributed APK or a report from hardware. Do not close a device report using a compile or screenshot alone.

| Issue | Status / next verification |
| --- | --- |
| #27 | The beta adds bottom system-bar insets on the affected UI. Confirm with real 3-button navigation and on rotation before closure. |
| #25 | The app supports Android's standard Work profile. AOSP normally allows one per Android parent user; OEM configuration can vary. Experimental full-user workspaces are a separate feature, not several Work-profile clones. The FAQ states the limit. |
| #22 | A package-scoped Work-widget allowlist is being evaluated through Android's documented profile-owner API. Widgets remain an opt-in disclosure of Work content to the Personal launcher, whose widget picker must support it. |
| #21 | The reporter confirmed existing shortcut and APK-opening changes. Retention of app-created installer copies is a separate issue. The public beta stays with the officially supported Shizuku distribution; no work on stealth variants or bypassing other apps' checks. |
| #19 | The original report came from HyperOS and the owner already asked for device/build details. Source review confirms profile-local enumeration and intentional exclusion of system-app freezing. Do not attribute an OEM notice to Harbor without evidence. The FAQ explains how to check the ordinary Work app path. |

Official Android sources: [device policy manager](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#addCrossProfileWidgetProvider(android.content.ComponentName,%20java.lang.String)), [managed profiles](https://developer.android.com/work/managed-profiles), [AOSP user types](https://source.android.com/docs/devices/admin/custom-user-types), [default user type factory](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/pm/UserTypeFactory.java).
