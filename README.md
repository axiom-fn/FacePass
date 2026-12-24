<div align="center">

<!-- Icon: a FacePass icon, e.g. docs/icon.png -->

# FacePass

### Use ColorOS face unlock for app authentication

**English** | [简体中文](README.zh-Hans.md) | [繁體中文](README.zh-Hant.md)

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![GitHub downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=GitHub%20downloads)](https://github.com/axiom-fn/FacePass/releases)
[![LSPosed downloads](https://img.shields.io/github/downloads/Xposed-Modules-Repo/io.github.axiom_fn.facepass/total?label=LSPosed%20downloads)](https://modules.lsposed.org/module/io.github.axiom_fn.facepass)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass is an LSPosed module that lets ColorOS face unlock be used for authentication in apps.

By default, ColorOS uses face only to unlock the screen, and apps can ask for fingerprint only. With FacePass, the apps you choose can use face as well, and you can limit when face is used by how the screen was unlocked, as protection for 2D face unlock.

<p align="center"><img src="docs/screenshots.png" width="560" alt="FacePass"></p>

## Features

### Face authentication

The apps you choose can use face. Face and fingerprint run together, and whichever passes first completes it. Works with the legacy fingerprint API, cloned apps and the lock screen.

### 2D face protection

Apps can use face only after the screen was unlocked with a password or fingerprint. Loose accepts either; Strict accepts only the password. Apps can be exempted one by one.

### Key-protected apps

Some apps protect sign-in data with a key that accepts only fingerprint by default. With the experimental "Keystore keys" option on, these apps can use face too. See [setup below](#key-protected-apps-1).

### Fluid Cloud

A lock and a face in Fluid Cloud while face recognition runs; the lock opens when it passes. Adjustable length. Also shown on the lock screen, which can be turned off.

### Island

An unfolding animation for face recognition, also when paying by NFC.

### Success sounds

A face success sound and an NFC success sound, customizable, and set per app if you like.

### Authentication prompt

Auto-continue as soon as face passes, set per app.

## Requirements

- ColorOS 17
- LSPosed with libxposed API 102

ColorOS 16 and earlier are not supported.

## Installation

1. Install FacePass, enable it in LSPosed, and select all scopes: "System Framework", "System UI" and "NFC Service". With any of them missing, FacePass shows "Inactive".
2. Reboot.
3. Open FacePass and choose the apps that should use face.

Download: [Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## Key-protected apps

Some apps protect sign-in data with a key that accepts only fingerprint by default. To use face with them:

1. Turn on "Keystore keys" in FacePass.
2. In the app's settings, turn fingerprint login off and on again.

This feature is experimental and changes how the system treats this kind of authentication. Whether to use it for apps that hold accounts, payments or other sensitive data is your own decision.

## How it works

- FacePass runs only in System Framework, System UI and NFC Service. It does not inject into any app.
- On ColorOS, face is not assigned any Android biometric security class, so the system does not offer it to apps. FacePass allows it only for the apps you choose, and only when face suits that authentication. Authentication tied to a key goes to fingerprint by default.
- With 2D face protection on, FacePass records whether the screen was unlocked with a password, a fingerprint or another way. It records only the way, never the password or any biometric data.
- Requests from apps using the legacy fingerprint API are routed into the system authentication prompt, so the apps themselves need no changes.
- With "Keystore keys" on, new keys created by an app also cover face. After face passes, the result is still checked by the system Keystore and the secure hardware under their own rules; FacePass takes no part in that check. Existing keys are not affected, which is why fingerprint login has to be turned on again in the app.
- Face images and matching are handled by the system and hardware. FacePass does not handle face data and only learns whether an authentication passed.
- For tap-to-pay, FacePass only tells whether a payment succeeded. It records no card number or amount, and does not change the payment.

## FAQ

### Face passes, but the app still asks for fingerprint

The app protects sign-in with a key. Follow the steps under "Key-protected apps".

### After turning on Keystore keys, the app asks for a password first

Some apps ask for the password once after biometrics are turned on again. Face works after that.

### The app says biometrics have changed

Some apps show this after Keystore keys is turned on or off, or after face is enrolled again. Turn fingerprint login on again in the app.

### An app is chosen, but only fingerprint appears this time

2D face protection may be on, and the screen was unlocked with face or Smart Lock. Unlock once more with your password or fingerprint, or set the app as "Exempt from 2D face protection".

### An app is chosen, but face does not appear

Check that "System Framework", "System UI" and "NFC Service" are all selected in LSPosed and that the device has been rebooted. If it still does not work, open an issue.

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
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
- [Haze](https://github.com/chrisbanes/haze)
- [Lottie](https://github.com/airbnb/lottie-android)

Third-party components and licenses: see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Copyright

Copyright © 2026 axiom-fn. FacePass may not be modified, reposted or redistributed, and its code may not be used in other projects, without the author's written permission. See [LICENSE](LICENSE) for the full terms.

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
