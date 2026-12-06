<img width="1024" height="576" alt="image_4b735e94" src="https://github.com/user-attachments/assets/4681694f-40fd-468a-bfb9-0486df1d892d" />


# Quick Pay (Google Pay & Payment Apps Edition)

LSPosed module with a built-in native Settings UI to launch **Google Wallet** (`PresentationModeActivity`), **any banking/NFC payment app**, or system **App Shortcuts** by double-pressing the power button on **Xiaomi HyperOS (Global / CN)** — similar to Apple Pay on iOS or Google Pixel.

> **Fork Notice:** This is an independent fork of [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet) (originally designed for Chinese Mi Wallet). Rewritten under a new package name (`io.github.mrsamagm.quickwallet`) so it does not conflict with the original module, adapted for Global & CN HyperOS, and upgraded into a **single universal APK** with a native Settings GUI, separate Locked/Unlocked screen targets, HyperOS camera suppression, auto-brightness QR boost, auto-NFC control, pocket protection, and live hook diagnostics.

---

## What's New in v1.2
- **HyperOS System Camera Suppression:** Blocks the system camera from launching simultaneously when double-pressing the power button (`ShortCutActionsUtils` & `GestureLauncherService`), eliminating the need to manually disable system gestures on Global/EEA/RU HyperOS ROMs.
- **Separate Targets (Locked vs. Unlocked Screen):** Configure two independent actions — e.g., launch **Google Wallet (NFC)** when double-pressing on a locked/off screen, and open a **Banking QR Scanner / App Shortcut** when the phone is already unlocked.
- **Auto-Brightness & Timeout Boost for QR Codes:** Temporarily raises screen brightness to 100% (switching off auto-brightness) and extends screen timeout to 60 seconds upon launch for reliable barcode/QR scanning at checkout, then automatically restores original display settings via timer or screen-off event.
- **Live Hook Diagnostics & Instant Test Trigger:** Built-in IPC status card in `SettingsActivity` showing active `system_server` hooks in real time (`MiuiSingleKeyRule`, `ShortCutActionsUtils`, `GestureLauncherService`, `ControlIPC`) alongside **Test** buttons to verify Activity or App Shortcut launches immediately.

## Previous Highlights (v1.1)
- **Unified Single APK (2-in-1):** Merged previous separate editions (`Blocked Screen` and `Unlocked Only`) into one universal APK.
- **Native Settings GUI (`SettingsActivity`):** Accessible directly from **LSPosed Manager** (gear icon) without home-screen launcher clutter. Supports automatic **Day / Night theme** and instant **Language switcher (`Auto / Русский / English`)**.
- **Smart Payment Activity & App Shortcuts Discovery:** Auto-detects **Google Wallet**, **NFC HCE wallets**, banking apps, exported payment Activities (`.PayActivity` / `.NfcActivity`), and system **App Shortcuts**, plus supports manual `package/activity` input.
- **Automatic NFC Management:** Optionally enables NFC on trigger and turns it back off after a configurable timeout (`Off / 1 / 2 / 5 min`).
- **Smart False-Trigger Protection:** Proximity sensor check (`Sensor.TYPE_PROXIMITY`) for Pocket Mode, active Call & Camera foreground exclusions, and adjustable debounce cooldown (`400 / 600 / 800 / 1000 ms`).

---

## Menu & Settings Overview
1. **Live Hook Status Card:** Displays real-time connection status with `system_server` and lists active hooked framework classes.
2. **Language / Язык (`Auto / Русский / English`):** Instant UI language switcher independent of firmware locale.
3. **Enable Module:** Master switch to enable or disable power-button interception.
4. **Work on Locked / Off Screen:** Wakes the display (`PowerManager.wakeUp`), invokes the native keyguard prompt (`IWindowManager.dismissKeyguard`), and opens your locked-screen target right after unlock (`ACTION_USER_PRESENT`).
5. **Suppress System Camera:** Prevents HyperOS / AOSP from opening the camera on double-press power button.
6. **Haptic Feedback:** Tactile pulse (`VibrationEffect.createOneShot`) on trigger and upon unlock.
7. **Auto-Enable NFC & Auto-Off Timer:** Turns NFC on when triggered and schedules automatic turn-off (`Off / 1 min / 2 min / 5 min`).
8. **Auto-Brightness Boost (QR / Barcode):** Temporarily sets brightness to 100% and extends screen timeout (`15 / 20 / 30 / 45 sec`, optionally on unlocked screen only) with automatic rollback.
9. **Smart Protection (Pocket / Calls / Camera / Cooldown):** Prevents accidental pocket triggers, respects active calls and camera usage, and lets you tune double-press debounce timing.
10. **Target Payment Apps (Locked & Unlocked + Test):** Independent target pickers for Locked Screen and Unlocked Screen with instant **Test** launch buttons and reset to **Google Wallet Quick Pay**.

---

## Technical Implementation (How It Works)
Quick Pay hooks power-button shortcut handlers inside `system_server` (`android`) and synchronizes user preferences via **New XSharedPreferences (LSPosed API 93+)** without background services:

| Hook / Component | Function |
| :--- | :--- |
| `MiuiSingleKeyRule` / `PowerKeyRule` | Intercepts `getFunction("double_click_power_key")` on HyperOS to bind the custom wallet action |
| `ShortCutActionsUtils.triggerFunction` | Intercepts triggered shortcut actions inside `system_server`, suppresses conflicting `launch_camera` calls, and launches the selected target |
| `GestureLauncherService` | Suppresses AOSP double-press power button camera gesture (`handleCameraGesture`) when enabled |
| `PhoneWindowManager` / `MiuiPhoneWindowManager` | Hooks `powerPress` for AOSP & fallback double-press power button compatibility |
| `ShortcutManager` / `LauncherApps` | Resolves and launches selected banking/wallet system **App Shortcuts** (`shortcut:pkg/id`) directly from `system_server` |
| `BrightnessController` | Temporarily adjusts `SCREEN_BRIGHTNESS` & `SCREEN_OFF_TIMEOUT` inside `system_server` with automatic rollback on timer or `ACTION_SCREEN_OFF` |
| `NfcAdapter` & `SensorManager` | Enables NFC on demand inside `system_server` and checks `TYPE_PROXIMITY` before waking a locked screen |
| `New XSharedPreferences` & `ControlIPC` | Shares settings (`MODE_WORLD_READABLE`) from `SettingsActivity` to `system_server` and provides live hook diagnostics / test launches |

---

## Requirements
- Xiaomi / Redmi / POCO running **HyperOS (Global / CN)** (Android 10–16+)
- Root access (**Magisk / KernelSU / APatch**)
- **LSPosed** (API 93+, including JingMatrix / Vector forks)
- **Google Wallet** (`com.google.android.apps.walletnfcrel`) or any supported NFC/banking payment app

## Tested Devices
- **Xiaomi MIX Fold 3 (CN)** — HyperOS `OS3.0.304.0.WMVCNXM` (Android 16)
- **Xiaomi 17T (Global)** — HyperOS `OS3.0.309.0.WPTMIXM`

## Installation & Setup
1. Download the unified APK (`QuickPay-v1.2.apk` / `app-release.apk`) from [**GitHub Releases**](https://github.com/MrSamAgm/QuickWallet/releases) or [**LSPosed Repo**](https://modules.lsposed.org/module/io.github.mrsamagm.quickwallet/).
2. Install the APK.
3. Open **LSPosed Manager** -> **Modules** -> enable **Quick Pay** and make sure **System Framework (`android`)** is selected in the scope.
4. **Reboot your device.**
5. Tap the **Settings** icon next to **Quick Pay** in **LSPosed Manager** to verify hook status, configure Locked/Unlocked payment targets, auto-brightness, NFC automation, and protection options.

---

## Описание на русском

LSPosed-модуль со встроенным графическим интерфейсом настроек для быстрого запуска **Google Кошелька (Google Wallet)** (`PresentationModeActivity`), **любого банковского / NFC-приложения оплаты** или системного ярлыка (**App Shortcut**) двойным нажатием кнопки питания на прошивках **Xiaomi HyperOS (Global / CN)** — по аналогии с Apple Pay на iOS или Google Pixel.

> **О форке:** Независимый форк модуля [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet) (изначально созданного для китайского Mi Wallet). Переведён на собственный пакет (`io.github.mrsamagm.quickwallet`) для отсутствия конфликтов с оригиналом, адаптирован под глобальные и китайские прошивки HyperOS и объединён в **единый универсальный APK** с полноценным GUI, раздельными целями для заблокированного и разблокированного экрана, подавлением системной камеры HyperOS, авто-яркостью для QR-кодов, автоуправлением NFC, защитой в кармане и живой диагностикой хуков.

### Что нового в v1.2:
- **Подавление системной камеры HyperOS:** Блокирует одновременный запуск системной камеры при двойном нажатии кнопки питания (`ShortCutActionsUtils` и `GestureLauncherService`) — больше не нужно вручную отключать системные жесты в настройках HyperOS.
- **Раздельные цели (Заблокированный / Разблокированный экран):** Возможность назначить два разных действия — например, открывать **Google Кошелёк (NFC)** при двойном нажатии на заблокированном/выключенном экране и запускать **сканер QR-кодов / ярлык банка**, когда смартфон уже разблокирован.
- **Авто-яркость и продление таймаута для QR-кодов:** Временно повышает яркость экрана до 100% (отключая автояркость) и продлевает время до выключения дисплея до 60 секунд для безошибочного считывания QR/штрихкодов на кассе, после чего автоматически возвращает прежние настройки экрана по таймеру или при блокировке.
- **Живая диагностика хуков и кнопка «Тест»:** В верхней части `SettingsActivity` отображается реальный статус связи с `system_server` и список активных хуков (`MiuiSingleKeyRule`, `ShortCutActionsUtils`, `GestureLauncherService`, `ControlIPC`), а кнопки **«Тест»** позволяют мгновенно проверить запуск выбранной Activity или ярлыка.

### Возможности из v1.1:
- **Единый универсальный APK (2-в-1):** Две прежние отдельные сборки (`Blocked Screen` и `Unlocked Only`) объединены в один общий APK-файл.
- **Графический интерфейс настроек (`SettingsActivity`):** Открывается по нажатию на шестерёнку напротив модуля в **LSPosed Manager** и не засоряет рабочий стол. Поддерживает тему **День / Ночь** и переключатель языка (**Auto / Русский / English**).
- **Умный автопоиск платёжных Activity и системных ярлыков (App Shortcuts):** Автоматически определяет **Google Кошелёк**, установленные **NFC-кошельки (HCE)**, банковские приложения, экспортируемые Activity оплаты (`.PayActivity` / `.NfcActivity`) и системные ярлыки (**App Shortcuts**), плюс поддерживает ручной ввод `пакет/активити`.
- **Автоматическое включение и выключение NFC:** Включает NFC при двойном нажатии и выключает обратно через заданный таймер (`Выкл / 1 мин / 2 мин / 5 мин`).
- **Умная защита от ложных срабатываний:** Проверка датчика приближения (`Sensor.TYPE_PROXIMITY`) для защиты в кармане, исключение во время звонков и съёмки на камеру, настройка интервала антидребезга (`400 / 600 / 800 / 1000 мс`).

### Описание пунктов меню настроек:
1. **Карточка статуса хуков:** Показывает состояние связи с `system_server` и перечень активных системных перехватчиков.
2. **Language / Язык (`Auto / Русский / English`):** Мгновенное переключение языка интерфейса модуля независимо от языка прошивки.
3. **Включить модуль:** Главный переключатель перехвата двойного нажатия кнопки питания.
4. **Работать на заблокированном / выключенном экране:** Пробуждает дисплей (`PowerManager.wakeUp`), вызывает системный запрос разблокировки и сразу после разблокировки открывает цель для заблокированного экрана (`ACTION_USER_PRESENT`).
5. **Подавлять системную камеру HyperOS:** Блокирует параллельный запуск камеры при двойном нажатии кнопки питания.
6. **Виброотклик:** Короткий тактильный импульс при двойном нажатии и повторный отклик при открытии кошелька после разблокировки.
7. **Авто-включение NFC и таймер выключения:** Включает NFC при запуске оплаты и выключает его обратно через `1 / 2 / 5 минут`.
8. **Авто-яркость для QR / штрихкодов:** Временно поднимает яркость до 100% и продлевает таймаут экрана (`15 / 20 / 30 / 45 сек`, опционально только для разблокированного экрана) с автоматическим возвратом настроек.
9. **Умная защита (карман / звонки / камера / интервал):** Защита от случайных нажатий в кармане, исключение во время разговора или съёмки на камеру и настройка задержки срабатывания.
10. **Цели оплаты (Блок / Разблок + Тест):** Независимый выбор цели для заблокированного и разблокированного экрана с кнопками мгновенного тестового запуска и сбросом на **Google Кошелёк**.

### Как работает перехват (Техническая реализация):
Модуль внедряется в системный процесс `system_server` (`android`) и получает настройки напрямую через **New XSharedPreferences (LSPosed API 93+)** без фоновых служб и лишней нагрузки на батарею:
- **`MiuiSingleKeyRule` / `PowerKeyRule`:** перехватывает `getFunction("double_click_power_key")` в HyperOS и назначает действие вызова кошелька.
- **`ShortCutActionsUtils.triggerFunction`:** перехватывает выполнение системного действия, подавляет конфликтующий вызов `launch_camera` и запускает выбранную цель.
- **`GestureLauncherService`:** блокирует стандартный AOSP-жест запуска камеры по двойному нажатию питания при активном модуле.
- **`PhoneWindowManager` / `MiuiPhoneWindowManager`:** хук метода `powerPress` для резервной совместимости со стандартной обработкой двойного нажатия AOSP/MIUI.
- **`ShortcutManager` и `LauncherApps`:** извлечение и прямой запуск системных ярлыков быстрого действия (**App Shortcuts**) из контекста `system_server`.
- **`BrightnessController`:** временное управление `SCREEN_BRIGHTNESS` и `SCREEN_OFF_TIMEOUT` из `system_server` с автоматическим откатом по таймеру или при выключении экрана.
- **`NfcAdapter` и `SensorManager`:** системное включение/выключение NFC и проверка датчика приближения перед пробуждением экрана.

### Протестировано на устройствах:
- **Xiaomi MIX Fold 3 (CN)** — HyperOS `OS3.0.304.0.WMVCNXM` (Android 16)
- **Xiaomi 17T (Global)** — HyperOS `OS3.0.309.0.WPTMIXM`

### Установка и настройка:
1. Скачайте единый APK (`QuickPay-v1.2.apk` / `app-release.apk`) во вкладке [**GitHub Releases**](https://github.com/MrSamAgm/QuickWallet/releases) или в каталоге [**LSPosed Repo**](https://modules.lsposed.org/module/io.github.mrsamagm.quickwallet/).
2. Установите APK, откройте **LSPosed Manager** -> **Модули**, активируйте **Quick Pay** и убедитесь, что в области действия отмечена **Система Android (`android`)**.
3. **Перезагрузите смартфон.**
4. Нажмите на иконку **Настроек (шестерёнку)** напротив модуля **Quick Pay** в **LSPosed Manager**, проверьте статус хуков, настройте цели для заблокированного и разблокированного экрана, авто-яркость и параметры защиты.
