<img width="1344" height="756" alt="QuickWallet Banner" src="https://github.com/user-attachments/assets/1f40d26f-fdc9-474b-8b13-cf2c965ba931" />

# QuickWallet (Google Pay Edition)

LSPosed module to launch **Google Wallet** contactless payment screen (`PresentationModeActivity`) by double-pressing the power button on **Xiaomi HyperOS (Global)** — similar to Apple Pay on iOS or Google Pixel.

> **Fork Notice:** This is an independent fork of [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet) (originally designed for Chinese Mi Wallet). Rewritten under a new package name (`io.github.mrsamagm.quickwallet`) so it does not conflict with the original module, adapted for Global HyperOS & Google Wallet, and enhanced with native screen-wake/unlock handling and haptic feedback.

---

## Features & Changes in This Fork
- **Independent Package (`io.github.mrsamagm.quickwallet`):** Can be installed alongside the original module without signature conflicts.
- **Google Wallet Integration:** Hooks `PowerKeyRule` / `ShortCutActionsUtils` inside `system_server` (`android`) and launches `com.google.android.apps.wallet.pmode.PresentationModeActivity`.
- **Smart Haptic Feedback:** Delivers a crisp tactile pulse (`VibrationEffect.createOneShot`) upon gesture trigger and again right when the payment card appears after unlocking.
- **2 Editions Available:**
  - **Blocked Screen (Full):** Works on both unlocked and locked/off screens — wakes the display, invokes the native system keyguard prompt (`IWindowManager.dismissKeyguard`), and opens the payment card immediately upon unlock (`ACTION_USER_PRESENT`).
  - **Unlocked Only:** Lightweight version that triggers only when the device is already unlocked.
- **Zero Overhead:** Runs natively inside `system_server` without Accessibility services, background daemons, or extra MIUI permissions.

## Requirements
- Xiaomi / Redmi / POCO running **HyperOS (Global / CN)** (Android 14–16+)
- Root access (**Magisk / KernelSU / APatch**)
- **LSPosed** (including JingMatrix / Vector forks)
- **Google Wallet** (`com.google.android.apps.walletnfcrel`)

## Tested Devices
- **Xiaomi MIX Fold 3 (CN)** — HyperOS `OS3.0.304.0.WMVCNXM` (Android 16)
- **Xiaomi 17T (Global)** — HyperOS `OS3.0.309.0.WPTMIXM`

## Installation & Setup
1. Download the desired APK from [**GitHub Releases**](https://github.com/MrSamAgm/QuickWallet/releases) or [**LSPosed Repo Releases**](https://github.com/Xposed-Modules-Repo/io.github.mrsamagm.quickwallet/releases):
   - **`QuickWallet-v1.0-all-and-blocked-screen.apk`** — Full version (works on both locked/off & unlocked screens).
   - **`QuickWallet-v1.0-all-unlocked-only.apk`** — Lightweight version (works only when unlocked).
2. Install the APK.
3. Open **LSPosed Manager** -> **Modules** -> enable **QuickWallet GPay** and make sure **System Framework (`android`)** is selected in the scope.
4. **Reboot your device.**

---

## Описание на русском

LSPosed-модуль для запуска экрана бесконтактной оплаты **Google Кошелька (Google Wallet)** двойным нажатием кнопки питания на глобальных прошивках **Xiaomi HyperOS**.

> **О форке:** Независимый форк модуля [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet) (изначально созданного для китайского Mi Wallet). Переведён на собственный пакет (`io.github.mrsamagm.quickwallet`) для отсутствия конфликтов с оригиналом, адаптирован под глобальный Google Кошелёк, дополнен пробуждением/разблокировкой экрана и тактильным виброоткликом.

### Основные возможности:
- **Независимый пакет (`io.github.mrsamagm.quickwallet`):** не конфликтует по подписи с оригинальным модулем в репозитории LSPosed.
- **Тактильный виброотклик:** чёткий одиночный импульс вибромотора при двойном нажатии кнопки и повторный отклик в момент появления карты после разблокировки.
- **2 варианта на выбор:**
  - **Blocked Screen (Полная версия):** работает как на разблокированном, так и на заблокированном/выключенном экране (пробуждает дисплей, поднимает системный экран ввода биометрии/ПИН-кода и сразу после разблокировки открывает карту).
  - **Unlocked Only:** облегчённая версия, срабатывающая только при разблокированном экране.
- **Без фоновой нагрузки:** работает нативно внутри `system_server` без Спец. возможностей (Accessibility) и ручной выдачи разрешений в настройках HyperOS.

### Протестировано на устройствах:
- **Xiaomi MIX Fold 3 (CN)** — HyperOS `OS3.0.304.0.WMVCNXM` (Android 16)
- **Xiaomi 17T (Global)** — HyperOS `OS3.0.309.0.WPTMIXM`

### Установка:
1. Скачайте нужный APK во вкладке [**GitHub Releases**](https://github.com/MrSamAgm/QuickWallet/releases) или [**LSPosed Repo Releases**](https://github.com/Xposed-Modules-Repo/io.github.mrsamagm.quickwallet/releases):
   - **`QuickWallet-v1.0-all-and-blocked-screen.apk`** — полная версия (работает как на разблокированном, так и на заблокированном/выключенном экране).
   - **`QuickWallet-v1.0-all-unlocked-only.apk`** — облегчённая версия (работает только на разблокированном экране).
2. Установите APK, активируйте модуль **QuickWallet GPay** в **LSPosed** (в области действия должна быть отмечена **Система Android / `android`**).
3. **Перезагрузите смартфон.**
