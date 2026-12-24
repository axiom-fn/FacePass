<div align="center">

<!-- 圖示：放一張 FacePass 圖示，例如 docs/icon.png -->

# FacePass

### 將 ColorOS 人臉解鎖用於 App 身份驗證

[English](README.md) | [简体中文](README.zh-Hans.md) | **繁體中文**

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![GitHub downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=GitHub%20downloads)](https://github.com/axiom-fn/FacePass/releases)
[![LSPosed downloads](https://img.shields.io/github/downloads/Xposed-Modules-Repo/io.github.axiom_fn.facepass/total?label=LSPosed%20downloads)](https://modules.lsposed.org/module/io.github.axiom_fn.facepass)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass 是一個 LSPosed 模組，讓 ColorOS 的人臉解鎖可以用於 App 的身份驗證。

ColorOS 的人臉預設只用於解鎖螢幕，App 的身份驗證只提供指紋。啟用 FacePass 後，勾選的 App 也可以使用人臉，並可依螢幕的解鎖方式限制何時使用人臉，作為 2D 人臉的安全防護。

<p align="center"><img src="docs/screenshots.png" width="560" alt="FacePass"></p>

## 功能

### 人臉驗證

勾選的 App 可用人臉驗證，人臉和指紋同時啟用，先通過的完成驗證。支援舊版指紋 API、分身 App 和鎖屏。

### 2D 人臉防護

只有用密碼或指紋解鎖螢幕後，App 才能用人臉。寬鬆兩種都可以，嚴格只認密碼；個別 App 可不受限制。

### 受密鑰保護的 App

部分 App 以密鑰保護登入資料，預設只接受指紋。開啟實驗性的「Keystore 密鑰解鎖」後，這類 App 也可以使用人臉。設定方法見[下方](#受密鑰保護的-app-1)。

### 流體雲

人臉辨識時，流體雲顯示鎖和人臉，通過即開鎖，長度可調。鎖屏也會顯示，可關閉。

### 動態島

人臉辨識展開動畫，感應付款時也會展開。

### 成功音效

人臉成功音效和感應成功音效，可自訂，每個 App 可分別設定。

### 驗證畫面

人臉通過後可自動繼續，每個 App 分別設定。

## 需要什麼

- ColorOS 17
- 支援 libxposed API 102 的 LSPosed

不支援 ColorOS 16 及更早版本。

## 安裝

1. 安裝 FacePass，在 LSPosed 中啟用，並勾選全部作用域：「系統框架」、「系統介面」和「NFC 服務」。少勾任何一個，FacePass 會顯示「未啟用」。
2. 重新開機。
3. 開啟 FacePass，勾選要使用人臉的 App。

下載：[Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## 受密鑰保護的 App

部分 App 以密鑰保護登入資料，預設只接受指紋。如需使用人臉：

1. 在 FacePass 開啟「Keystore 密鑰解鎖」。
2. 在該 App 的設定中，關閉指紋登入後再重新開啟。

此為實驗性功能，會改變系統對這類驗證的既有判定。是否用於涉及帳戶、付款或其他敏感資料的 App，請自行評估。

## 運作方式

- FacePass 只作用在「系統框架」、「系統介面」和「NFC 服務」，不會注入任何 App。
- ColorOS 的人臉在 Android 中不屬於任何安全等級，因此系統不開放給 App 使用。FacePass 只在勾選的 App、且該次驗證適合使用人臉時放行；涉及密鑰的驗證，預設交由指紋處理。
- 開啟 2D 人臉防護時，FacePass 會記錄螢幕是以密碼、指紋或其他方式解鎖；只記錄方式，不經手密碼或生物辨識資料。
- 使用舊版指紋 API 的 App，其驗證請求會轉入系統的驗證畫面，因此不需改動 App 本身。
- 開啟「Keystore 密鑰解鎖」後，App 建立新密鑰時會同時納入人臉；人臉通過後，驗證結果仍交由系統的 Keystore 與安全晶片依其原有機制檢查，FacePass 不介入該判定。既有密鑰不受影響，因此需要在 App 中重新開啟指紋登入。
- 臉部影像與比對由系統與硬體處理，FacePass 不經手臉部資料，僅能得知該次驗證是否通過。
- 感應付款只判斷這次有沒有付款成功，不記錄卡號、金額，也不改動付款過程。

## 常見問題

### 人臉通過後，App 仍要求指紋

該 App 以密鑰保護登入。請依「受密鑰保護的 App」的步驟設定。

### 開啟 Keystore 密鑰解鎖後，App 要求先輸入密碼

部分 App 在重新開啟生物辨識後，會要求先輸入一次密碼，之後即可使用人臉。

### App 說「生物辨識已變更」

開關 Keystore 密鑰解鎖或重新錄入人臉後，部分 App 會出現此提示。在 App 中重新開啟指紋登入即可。

### 已勾選 App，但這次只出現指紋

可能是開啟了 2D 人臉防護，而螢幕是以人臉或智慧解鎖解開的。用密碼或指紋重新解鎖一次，或將該 App 設為「不受 2D 人臉防護限制」。

### 已勾選 App，但沒有出現人臉

請確認 LSPosed 中已勾選「系統框架」、「系統介面」和「NFC 服務」，並已重新開機。若仍無法使用，請至 Issues 回報。

## 回報問題

回報前請先搜尋 [Issues](https://github.com/axiom-fn/FacePass/issues) 是否已有相同問題。回報時請附上 App 名稱，以及 LSPosed 日誌中標記為 `FacePass` 的紀錄。

## 免責聲明

- FacePass 以學習與研究為目的提供，不含任何明示或默示的擔保。是否安裝與使用，由使用者自行決定並承擔相關風險。
- FacePass 透過 LSPosed 變更系統行為，這類操作本身具有風險，亦可能不符合裝置或相關服務的使用條款。使用前請自行評估。
- 作者不對因使用 FacePass 而可能發生的資料遺失、裝置異常、帳戶或財產損失承擔責任。
- FacePass 由第三方獨立開發，與 OPPO、ColorOS 及文中提及的其他產品、服務或品牌均無關聯，亦未獲其認可或授權。

## 致謝

- [LSPosed](https://github.com/LSPosed/LSPosed)
- [libxposed](https://github.com/libxposed/api)
- [Miuix](https://github.com/compose-miuix-ui/miuix)
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
- [Haze](https://github.com/chrisbanes/haze)
- [Lottie](https://github.com/airbnb/lottie-android)

第三方元件與授權見 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

## 版權

版權所有 © 2026 axiom-fn。未經作者書面同意，不得修改、轉載或散布 FacePass，亦不得將程式碼用於其他專案。完整條款見 [LICENSE](LICENSE)。

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
