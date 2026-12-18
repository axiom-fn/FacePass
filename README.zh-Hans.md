<div align="center">

<!-- 图标：放一张 FacePass 图标，例如 docs/icon.png -->

# FacePass

### 将 ColorOS 人脸解锁用于 App 身份验证

[English](README.md) | **简体中文** | [繁體中文](README.zh-Hant.md)

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=Downloads)](https://github.com/axiom-fn/FacePass/releases)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass 是一个 LSPosed 模块，让 ColorOS 的人脸解锁可以用于 App 的身份验证。

ColorOS 的人脸默认只用于解锁屏幕，App 的身份验证只提供指纹。启用 FacePass 后，勾选的 App 也可以使用人脸，并可按屏幕的解锁方式限制何时使用人脸，作为 2D 人脸的安全防护。

<!-- 截图：流体云开锁的 GIF、验证界面、设置页，三张并排 -->

## 功能

### 刷脸验证

App 调起系统的验证界面时，人脸和指纹同时启用，先通过的一方完成验证。

- 只对勾选的 App 生效，其他 App 保持原样。
- 人脸未通过时，可直接改用指纹。
- 人脸无法完成的验证，会改由指纹处理。
- 支持使用旧版指纹接口的 App 与应用分身。
- 从锁屏打开的 App 同样适用。

### 解锁方式限制

ColorOS 的人脸是 2D 识别，安全性不如指纹。开启后，只有屏幕以你信任的方式解锁时，App 才可使用人脸；否则只用指纹。

- 关闭：App 随时可使用人脸。
- 宽松：用密码或指纹解锁屏幕后，App 才可使用人脸。
- 严格：用密码解锁屏幕后，App 才可使用人脸。

判断依据是这次解锁屏幕的方式，直到下次锁屏为止；用人脸或智能解锁解开屏幕时，App 只用指纹。单个 App 可设为“不受解锁方式限制”。

开启后，锁屏也会跟着调整：

- 停在锁屏时只能用指纹；上滑，等密码页完全出现后，人脸才会开始识别。
- 严格：在锁屏下滑会直接打开密码页，只能输入密码。从状态栏、通知或指纹区开始下滑，保持原样。

### 受密钥保护的 App

部分 App 用密钥保护登录数据，默认只接受指纹。开启实验性的「Keystore 密钥解锁」后，这类 App 也可以使用人脸。设置方法见[下方](#受密钥保护的-app-1)。

### 流体云

人脸识别期间，流体云会显示一把锁和一张人脸，锁表示当前的状态：

- 识别中：锁为关闭状态。
- 未通过：锁左右摇动。
- 通过：锁打开。

长度可在 FacePass 中调整，拖动时实时预览。

### 验证界面

- 每个 App 可分别设置：人脸通过后直接继续，或需点击「继续」。
- 背景仅轻微变暗。

### 设置页

采用 Miuix 风格，支持简体中文、繁体中文与英文，或跟随系统语言。可搜索 App，并可显示系统 App。

## 需要什么

- ColorOS 17
- 支持 libxposed API 102 的 LSPosed

不支持 ColorOS 16 及更早版本。

## 安装

1. 安装 FacePass，在 LSPosed 中启用，并勾选「系统框架」与「系统界面」。
2. 重启手机。
3. 打开 FacePass，勾选要使用人脸的 App。

下载：[Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## 受密钥保护的 App

部分 App 用密钥保护登录数据，默认只接受指纹。如需使用人脸：

1. 在 FacePass 开启「Keystore 密钥解锁」。
2. 在该 App 的设置中，关闭指纹登录后再重新开启。

此为实验性功能，会改变系统对这类验证的既有判定。是否用于涉及账户、支付或其他敏感数据的 App，请自行评估。

## 工作方式

- FacePass 只作用于「系统框架」和「系统界面」，不会注入任何 App。
- ColorOS 的人脸在 Android 中不属于任何安全等级，因此系统不开放给 App 使用。FacePass 只在勾选的 App、且该次验证适合使用人脸时放行；涉及密钥的验证，默认交由指纹处理。
- 开启解锁方式限制时，FacePass 会记录屏幕是用密码、指纹还是其他方式解锁；只记录方式，不接触密码或生物识别数据。
- 使用旧版指纹 API 的 App，其验证请求会转入系统的验证界面，因此无需改动 App 本身。
- 开启「Keystore 密钥解锁」后，App 创建新密钥时会同时纳入人脸；人脸通过后，验证结果仍交由系统的 Keystore 与安全芯片按其原有机制检查，FacePass 不介入该判定。已有密钥不受影响，因此需要在 App 中重新开启指纹登录。
- 面部图像与比对由系统与硬件处理，FacePass 不经手面部数据，仅能得知该次验证是否通过。

## 常见问题

### 人脸通过后，App 仍要求指纹

该 App 用密钥保护登录。请按「受密钥保护的 App」的步骤设置。

### 开启 Keystore 密钥解锁后，App 要求先输入密码

部分 App 在重新开启生物识别后，会要求先输入一次密码，之后即可使用人脸。

### App 提示「生物识别已变更」

开关 Keystore 密钥解锁或重新录入人脸后，部分 App 会出现此提示。在 App 中重新开启指纹登录即可。

### 已勾选 App，但这次只出现指纹

可能是开启了解锁方式限制，而屏幕是用人脸或智能解锁解开的。用密码或指纹重新解锁一次，或将该 App 设为“不受解锁方式限制”。

### 已勾选 App，但没有出现人脸

请确认 LSPosed 中已勾选「系统框架」与「系统界面」，并已重启手机。如仍无法使用，请到 Issues 反馈。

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

## 版权

版权所有 © 2026 axiom-fn。未经作者书面同意，不得修改、转载或分发 FacePass，也不得将代码用于其他项目。完整条款见 [LICENSE](LICENSE)。

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
