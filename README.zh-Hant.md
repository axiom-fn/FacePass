<div align="center">

<!-- 圖示：放一張 FacePass 圖示，例如 docs/icon.png -->

# FacePass

### 將 ColorOS 人臉解鎖用於 App 身份驗證

[English](README.md) | [简体中文](README.zh-Hans.md) | **繁體中文**

[![Release](https://img.shields.io/github/v/release/axiom-fn/FacePass?label=Release)](https://github.com/axiom-fn/FacePass/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/axiom-fn/FacePass/total?label=Downloads)](https://github.com/axiom-fn/FacePass/releases)
![ColorOS](https://img.shields.io/badge/ColorOS-17-1f6feb)
![LSPosed](https://img.shields.io/badge/LSPosed-API%20102-8957e5)

</div>

FacePass 是一個 LSPosed 模組，讓 ColorOS 的人臉解鎖可以用於 App 的身份驗證。

ColorOS 的人臉預設只用於解鎖螢幕，App 的身份驗證只提供指紋。啟用 FacePass 後，勾選的 App 也可以使用人臉，並可依螢幕的解鎖方式限制何時使用人臉，作為 2D 人臉的安全防護。

<!-- 截圖：流體雲開鎖的 GIF、驗證畫面、設定頁，三張並排 -->

## 功能

### 刷臉驗證

App 叫出系統的驗證畫面時，人臉和指紋同時啟用，先通過的一方完成驗證。

- 只對勾選的 App 生效，其他 App 維持原樣。
- 人臉未通過時，可直接改用指紋。
- 人臉無法完成的驗證，會改由指紋處理。
- 支援使用舊版指紋介面的 App 與分身 App。
- 從鎖屏開啟的 App 同樣適用。

### 解鎖方式限制

ColorOS 的人臉是 2D 辨識，安全性不如指紋。開啟後，只有螢幕以你信任的方式解鎖時，App 才可使用人臉；否則只用指紋。

- 關閉：App 隨時可使用人臉。
- 寬鬆：以密碼或指紋解鎖螢幕後，App 才可使用人臉。
- 嚴格：以密碼解鎖螢幕後，App 才可使用人臉。

判斷依據是這次解鎖螢幕的方式，直到下次鎖屏為止；以人臉或智慧解鎖解開螢幕時，App 只用指紋。個別 App 可設為「不受解鎖方式限制」。

開啟後，鎖屏也會跟著調整：

- 停在鎖屏時只能用指紋；上滑，等密碼頁完全出現後，人臉才會開始辨識。
- 嚴格：在鎖屏往下滑會直接打開密碼頁，只能輸入密碼。從狀態列、通知或指紋區開始往下滑，維持原樣。

### 受密鑰保護的 App

部分 App 以密鑰保護登入資料，預設只接受指紋。開啟實驗性的「Keystore 密鑰解鎖」後，這類 App 也可以使用人臉。設定方法見[下方](#受密鑰保護的-app-1)。

### 流體雲

人臉辨識期間，流體雲會顯示一把鎖和一張人臉，鎖表示目前的狀態：

- 辨識中：鎖為關閉狀態。
- 未通過：鎖左右搖動。
- 通過：鎖打開。

長度可在 FacePass 中調整，拖動時即時預覽。

### 驗證畫面

- 每個 App 可分別設定：人臉通過後直接繼續，或須點選「繼續」。
- 背景僅輕微變暗。

### 設定頁

採用 Miuix 風格，支援簡體中文、繁體中文與英文，或跟隨系統語言。可搜尋 App，並可顯示系統 App。

## 需要什麼

- ColorOS 17
- 支援 libxposed API 102 的 LSPosed

不支援 ColorOS 16 及更早版本。

## 安裝

1. 安裝 FacePass，在 LSPosed 中啟用，並勾選「系統框架」與「系統介面」。
2. 重新開機。
3. 開啟 FacePass，勾選要使用人臉的 App。

下載：[Releases](https://github.com/axiom-fn/FacePass/releases/latest)

## 受密鑰保護的 App

部分 App 以密鑰保護登入資料，預設只接受指紋。如需使用人臉：

1. 在 FacePass 開啟「Keystore 密鑰解鎖」。
2. 在該 App 的設定中，關閉指紋登入後再重新開啟。

此為實驗性功能，會改變系統對這類驗證的既有判定。是否用於涉及帳戶、付款或其他敏感資料的 App，請自行評估。

## 運作方式

- FacePass 只作用在「系統框架」和「系統介面」，不會注入任何 App。
- ColorOS 的人臉在 Android 中不屬於任何安全等級，因此系統不開放給 App 使用。FacePass 只在勾選的 App、且該次驗證適合使用人臉時放行；涉及密鑰的驗證，預設交由指紋處理。
- 開啟解鎖方式限制時，FacePass 會記錄螢幕是以密碼、指紋或其他方式解鎖；只記錄方式，不經手密碼或生物辨識資料。
- 使用舊版指紋 API 的 App，其驗證請求會轉入系統的驗證畫面，因此不需改動 App 本身。
- 開啟「Keystore 密鑰解鎖」後，App 建立新密鑰時會同時納入人臉；人臉通過後，驗證結果仍交由系統的 Keystore 與安全晶片依其原有機制檢查，FacePass 不介入該判定。既有密鑰不受影響，因此需要在 App 中重新開啟指紋登入。
- 臉部影像與比對由系統與硬體處理，FacePass 不經手臉部資料，僅能得知該次驗證是否通過。

## 常見問題

### 人臉通過後，App 仍要求指紋

該 App 以密鑰保護登入。請依「受密鑰保護的 App」的步驟設定。

### 開啟 Keystore 密鑰解鎖後，App 要求先輸入密碼

部分 App 在重新開啟生物辨識後，會要求先輸入一次密碼，之後即可使用人臉。

### App 說「生物辨識已變更」

開關 Keystore 密鑰解鎖或重新錄入人臉後，部分 App 會出現此提示。在 App 中重新開啟指紋登入即可。

### 已勾選 App，但這次只出現指紋

可能是開啟了解鎖方式限制，而螢幕是以人臉或智慧解鎖解開的。用密碼或指紋重新解鎖一次，或將該 App 設為「不受解鎖方式限制」。

### 已勾選 App，但沒有出現人臉

請確認 LSPosed 中已勾選「系統框架」與「系統介面」，並已重新開機。若仍無法使用，請至 Issues 回報。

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

## 版權

版權所有 © 2026 axiom-fn。未經作者書面同意，不得修改、轉載或散布 FacePass，亦不得將程式碼用於其他專案。完整條款見 [LICENSE](LICENSE)。

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=axiom-fn/FacePass&type=Date)](https://star-history.com/#axiom-fn/FacePass&Date)
