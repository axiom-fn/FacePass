<div align="center">

<!-- Icon: a FacePass icon, e.g. docs/icon.png -->

# FacePass

### Use ColorOS face unlock for app authentication

**English** | [简体中文](README.zh-Hans.md) | [繁體中文](README.zh-Hant.md)

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=Downloads)](https://github.com/axiom-fn/FacePass/releases)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass is an LSPosed module that lets ColorOS face unlock be used for authentication in apps.

By default, ColorOS uses face only to unlock the screen, and apps can ask for fingerprint only. With FacePass, the apps you choose can use face as well, and you can limit when face is used by how the screen was unlocked, as protection for 2D face unlock.

<!-- Screenshots: Fluid Cloud lock GIF, the prompt, the settings page, side by side -->

## Features

### Face authentication

When an app shows the system authentication prompt, face and fingerprint are both active, and whichever passes first completes it.

- Applies only to the apps you choose. Other apps are unchanged.
- If face fails, you can switch to fingerprint right away.
- Authentication that face cannot complete is handed to fingerprint.
- Works with apps that use the legacy fingerprint API, and with cloned apps.
- Also works for apps opened from the lock screen.

### Unlock requirement

ColorOS face unlock is 2D and less secure than fingerprint. With this on, apps can use face only after the screen was unlocked in a way you trust; otherwise they use fingerprint only.

- Off: apps can use face at any time.
- Loose: apps can use face after the screen is unlocked with a password or fingerprint.
- Strict: apps can use face after the screen is unlocked with a password.

It goes by how the screen was last unlocked, until it locks again. If the screen was unlocked with face or Smart Lock, apps use fingerprint only. Individual apps can be set as "Exempt from unlock requirement".

With this on, the lock screen changes as well:

- On the lock screen, only fingerprint works. Swipe up, and face unlock starts once the password screen is fully shown.
- Strict: swiping down on the lock screen opens the password screen directly, and only the password is accepted. Swiping down from the status bar, notifications or the fingerprint area works as before.

### Key-protected apps

Some apps protect sign-in data with a key that accepts only fingerprint by default. With the experimental "Keystore keys" option on, these apps can use face too. See [setup below](#key-protected-apps-1).

### Fluid Cloud

While face recognition runs, Fluid Cloud shows a lock and a face. The lock reflects the current state:

- Scanning: the lock is closed.
- Not recognized: the lock shakes.
- Recognized: the lock opens.

Its length can be adjusted in FacePass, with a live preview while dragging.

### Authentication prompt

- Per app: continue as soon as face passes, or wait for a tap on "Continue".
- The background dims only slightly.

### Settings

Built with Miuix. Available in Simplified Chinese, Traditional Chinese and English, or follows the system language. Apps can be searched, and system apps can be shown.

## Requirements

- ColorOS 17
- LSPosed with libxposed API 102

ColorOS 16 and earlier are not supported.

## Installation

1. Install FacePass, enable it in LSPosed, and select "System Framework" and "System UI".
2. Reboot.
3. Open FacePass and choose the apps that should use face.

Download: [Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## Key-protected apps

Some apps protect sign-in data with a key that accepts only fingerprint by default. To use face with them:

1. Turn on "Keystore keys" in FacePass.
2. In the app's settings, turn fingerprint login off and on again.

This feature is experimental and changes how the system treats this kind of authentication. Whether to use it for apps that hold accounts, payments or other sensitive data is your own decision.

## How it works

- FacePass runs only in System Framework and System UI. It does not inject into any app.
- On ColorOS, face is not assigned any Android biometric security class, so the system does not offer it to apps. FacePass allows it only for the apps you choose, and only when face suits that authentication. Authentication tied to a key goes to fingerprint by default.
- With the unlock requirement on, FacePass records whether the screen was unlocked with a password, a fingerprint or another way. It records only the way, never the password or any biometric data.
- Requests from apps using the legacy fingerprint API are routed into the system authentication prompt, so the apps themselves need no changes.
- With "Keystore keys" on, new keys created by an app also cover face. After face passes, the result is still checked by the system Keystore and the secure hardware under their own rules; FacePass takes no part in that check. Existing keys are not affected, which is why fingerprint login has to be turned on again in the app.
- Face images and matching are handled by the system and hardware. FacePass does not handle face data and only learns whether an authentication passed.

## FAQ

### Face passes, but the app still asks for fingerprint

The app protects sign-in with a key. Follow the steps under "Key-protected apps".

### After turning on Keystore keys, the app asks for a password first

Some apps ask for the password once after biometrics are turned on again. Face works after that.

### The app says biometrics have changed

Some apps show this after Keystore keys is turned on or off, or after face is enrolled again. Turn fingerprint login on again in the app.

### An app is chosen, but only fingerprint appears this time

The unlock requirement may be on, and the screen was unlocked with face or Smart Lock. Unlock once more with your password or fingerprint, or set the app as "Exempt from unlock requirement".

### An app is chosen, but face does not appear

Check that "System Framework" and "System UI" are selected in LSPosed and that the device has been rebooted. If it still does not work, open an issue.

## Reporting issues

Search [Issues](https://github.com/axiom-fn/FacePass/issues) first to see whether the problem has already been reported. Include the app name and the LSPosed log entries tagged `FacePass`.

## Disclaimer

- FacePass is provided for learning and research, without warranty of any kind, express or implied. Installing and using it is your own decision and at your own risk.
- FacePass changes system behavior through LSPosed. Such changes carry risk in themselves and may not comply with the terms of the device or related services. Assess this before use.
- The author is not liable for data loss, device malfunction, or loss of accounts or property that may result from using FacePass.
- FacePass is developed independently by a third party. It is not affiliated with, endorsed or authorized by OPPO, ColorOS, or any other product, service or brand mentioned here.

## Acknowledgements

- [LSPosed](https://github.com/LSPosed/LSPosed)
- [libxposed](https://github.com/libxposed/api)
- [Miuix](https://github.com/compose-miuix-ui/miuix)

## Copyright

Copyright © 2026 axiom-fn. FacePass may not be modified, reposted or redistributed, and its code may not be used in other projects, without the author's written permission. See [LICENSE](LICENSE) for the full terms.

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
