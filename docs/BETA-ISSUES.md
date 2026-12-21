# Open issue triage for the Harbor beta

A fix in a branch is not a distributed APK or a report from hardware. Do not close a device report using a compile or screenshot alone.

| Issue | Status / next verification |
| --- | --- |
| #27 | The beta adds bottom system-bar insets on the affected UI. Confirm with real 3-button navigation and on rotation before closure. |
| #25 | The app supports Android's standard Work profile. AOSP normally allows one per Android parent user; OEM configuration can vary. Experimental full-user workspaces are a separate feature, not several Work-profile clones. The FAQ states the limit. |
| #22 | On Android 11 or later, the private application state and package-scoped Android allowlist are checked before and after each write. Opt-in confirmation warns that Work content becomes visible on the Personal launcher. This builds on the original implementation from PR #23; a real compatible launcher must still prove add/revoke. |
| #21 | The reporter confirmed existing shortcut and APK-opening changes. An APK opened for installation now uses a Harbor-owned temporary copy, not Downloads. A confirmed successful installer result deletes only that copy; when Android provides no confirmation, the private copy remains available for retry or normal cache reclamation. The original source and existing downloads are not touched. Non-APK/multiple-file imports retain the normal Downloads flow. Physical installer verification still required. |
| #19 | The original report came from HyperOS and the owner already asked for device/build details. Source review confirms profile-local enumeration and intentional exclusion of system-app freezing. Do not attribute an OEM notice to Harbor without evidence. The FAQ explains how to check the ordinary Work app path. |

Official Android sources: [device policy manager](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#addCrossProfileWidgetProvider(android.content.ComponentName,%20java.lang.String)), [managed profiles](https://developer.android.com/work/managed-profiles), [AOSP user types](https://source.android.com/docs/devices/admin/custom-user-types), [default user type factory](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/pm/UserTypeFactory.java).
