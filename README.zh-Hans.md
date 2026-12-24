<div align="center">

<!-- 图标：放一张 FacePass 图标，例如 docs/icon.png -->

# FacePass

### 将 ColorOS 人脸解锁用于 App 身份验证

[English](README.md) | **简体中文** | [繁體中文](README.zh-Hant.md)

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![GitHub downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=GitHub%20downloads)](https://github.com/axiom-fn/FacePass/releases)
[![LSPosed downloads](https://img.shields.io/github/downloads/Xposed-Modules-Repo/io.github.axiom_fn.facepass/total?label=LSPosed%20downloads)](https://modules.lsposed.org/module/io.github.axiom_fn.facepass)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass 是一个 LSPosed 模块，让 ColorOS 的人脸解锁可以用于 App 的身份验证。

ColorOS 的人脸默认只用于解锁屏幕，App 的身份验证只提供指纹。启用 FacePass 后，勾选的 App 也可以使用人脸，并可按屏幕的解锁方式限制何时使用人脸，作为 2D 人脸的安全防护。

<p align="center"><img src="docs/screenshots.png" width="560" alt="FacePass"></p>

## 功能

### 人脸验证

勾选的 App 可用人脸验证，人脸和指纹同时启用，先通过的完成验证。支持旧版指纹 API、应用分身和锁屏。

### 2D 人脸防护

只有用密码或指纹解锁屏幕后，App 才能用人脸。宽松两种都可以，严格只认密码；单个 App 可不受限制。

### 受密钥保护的 App

部分 App 用密钥保护登录数据，默认只接受指纹。开启实验性的「Keystore 密钥解锁」后，这类 App 也可以使用人脸。设置方法见[下方](#受密钥保护的-app-1)。

### 流体云

人脸识别时，流体云显示锁和人脸，通过即开锁，长度可调。锁屏也会显示，可关闭。

### 灵动岛

人脸识别展开动画，感应付款时也会展开。

### 成功音效

人脸成功音效和感应成功音效，可自定义，每个 App 可分别设置。

### 验证界面

人脸通过后可自动继续，每个 App 分别设置。

## 需要什么

- ColorOS 17
- 支持 libxposed API 102 的 LSPosed

不支持 ColorOS 16 及更早版本。

## 安装

1. 安装 FacePass，在 LSPosed 中启用，并勾选全部作用域：「系统框架」、「系统界面」和「NFC 服务」。少勾任何一个，FacePass 会显示「未启用」。
2. 重启手机。
3. 打开 FacePass，勾选要使用人脸的 App。

下载：[Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## 受密钥保护的 App

部分 App 用密钥保护登录数据，默认只接受指纹。如需使用人脸：

1. 在 FacePass 开启「Keystore 密钥解锁」。
2. 在该 App 的设置中，关闭指纹登录后再重新开启。

此为实验性功能，会改变系统对这类验证的既有判定。是否用于涉及账户、支付或其他敏感数据的 App，请自行评估。

## 工作方式

- FacePass 只作用于「系统框架」、「系统界面」和「NFC 服务」，不会注入任何 App。
- ColorOS 的人脸在 Android 中不属于任何安全等级，因此系统不开放给 App 使用。FacePass 只在勾选的 App、且该次验证适合使用人脸时放行；涉及密钥的验证，默认交由指纹处理。
- 开启 2D 人脸防护时，FacePass 会记录屏幕是用密码、指纹还是其他方式解锁；只记录方式，不接触密码或生物识别数据。
- 使用旧版指纹 API 的 App，其验证请求会转入系统的验证界面，因此无需改动 App 本身。
- 开启「Keystore 密钥解锁」后，App 创建新密钥时会同时纳入人脸；人脸通过后，验证结果仍交由系统的 Keystore 与安全芯片按其原有机制检查，FacePass 不介入该判定。已有密钥不受影响，因此需要在 App 中重新开启指纹登录。
- 面部图像与比对由系统与硬件处理，FacePass 不经手面部数据，仅能得知该次验证是否通过。
- 感应付款只判断这次是否付款成功，不记录卡号、金额，也不改动付款过程。

## 常见问题

### 人脸通过后，App 仍要求指纹

该 App 用密钥保护登录。请按「受密钥保护的 App」的步骤设置。

### 开启 Keystore 密钥解锁后，App 要求先输入密码

部分 App 在重新开启生物识别后，会要求先输入一次密码，之后即可使用人脸。

### App 提示「生物识别已变更」

开关 Keystore 密钥解锁或重新录入人脸后，部分 App 会出现此提示。在 App 中重新开启指纹登录即可。

### 已勾选 App，但这次只出现指纹

可能是开启了 2D 人脸防护，而屏幕是用人脸或智能解锁解开的。用密码或指纹重新解锁一次，或将该 App 设为「不受 2D 人脸防护限制」。

### 已勾选 App，但没有出现人脸

请确认 LSPosed 中已勾选「系统框架」、「系统界面」和「NFC 服务」，并已重启手机。如仍无法使用，请到 Issues 反馈。

## 反馈问题

反馈前请先搜索 [Issues](https://github.com/axiom-fn/FacePass/issues) 是否已有相同问题。反馈时请附上 App 名称，以及 LSPosed 日志中标记为 `FacePass` 的记录。

## 免责声明

- FacePass 以学习与研究为目的提供，不含任何明示或默示的担保。是否安装与使用，由用户自行决定并承担相关风险。
- FacePass 通过 LSPosed 更改系统行为，这类操作本身具有风险，也可能不符合设备或相关服务的使用条款。使用前请自行评估。
- 作者不对因使用 FacePass 而可能发生的数据丢失、设备异常、账户或财产损失承担责任。
- FacePass 由第三方独立开发，与 OPPO、ColorOS 及文中提及的其他产品、服务或品牌均无关联，也未获其认可或授权。

## 致谢

- [LSPosed](https://github.com/LSPosed/LSPosed)
- [libxposed](https://github.com/libxposed/api)
- [Miuix](https://github.com/compose-miuix-ui/miuix)
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
- [Haze](https://github.com/chrisbanes/haze)
- [Lottie](https://github.com/airbnb/lottie-android)

第三方组件与许可见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

## 版权

版权所有 © 2026 axiom-fn。未经作者书面同意，不得修改、转载或分发 FacePass，也不得将代码用于其他项目。完整条款见 [LICENSE](LICENSE)。

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
