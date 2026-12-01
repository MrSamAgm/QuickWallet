<img width="1024" height="576" alt="image_4b735e94" src="https://github.com/user-attachments/assets/4681694f-40fd-468a-bfb9-0486df1d892d" />


# Quick Pay (Google Pay & Payment Apps Edition)

LSPosed module with a built-in native Settings UI to launch **Google Wallet** (`PresentationModeActivity`), **any banking/NFC payment app**, or system **App Shortcuts** by double-pressing the power button on **Xiaomi HyperOS (Global / CN)** — similar to Apple Pay on iOS or Google Pixel.

> **Fork Notice:** This is an independent fork of [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet) (originally designed for Chinese Mi Wallet). Rewritten under a new package name (`io.github.mrsamagm.quickwallet`) so it does not conflict with the original module, adapted for Global & CN HyperOS, and massively upgraded in **v1.1** by uniting previous separate editions into a **single universal APK** with a native Settings GUI, auto-NFC control, pocket protection, smart payment Activity & App Shortcuts discovery.

---

## What's New in v1.1 (Major Update)
- **Unified Single APK (2-in-1):** The previous two separate builds (`Blocked Screen` and `Unlocked Only`) are now **merged into one universal APK**. You can switch lock-screen behavior on the fly inside the module settings without reinstalling.
- **Native Settings GUI (`SettingsActivity`):** Accessible directly from **LSPosed Manager** (tap the settings icon next to the module) without cluttering your home screen launcher. Features automatic **Day / Night theme** adaptation and instant **Language switcher (`Auto / Русский / English`)**.
- **Smart Payment Activity & App Shortcuts Discovery:** Automatically detects **Google Wallet** (fast `PresentationModeActivity`), any newly installed **NFC HCE wallets and banking apps** (scans HCE services, payment keywords, and exported payment Activities like `.PayActivity` / `.NfcActivity`), as well as system **App Shortcuts** (quick actions like QR / NFC pay), plus supports manual `package/activity` input.
- **Automatic NFC Management:** Optionally enables NFC automatically when double-pressing the power button and turns it back off after a configurable timeout (`1 / 2 / 5 min`) if it was originally disabled.
- **Smart False-Trigger Protection:**
  - **Pocket Mode:** Checks the proximity sensor (`Sensor.TYPE_PROXIMITY`) when the screen is off so the phone won't wake or open your wallet in a pocket or bag.
  - **Call & Camera Exclusions:** Automatically skips interception during active voice/VoIP calls (`AudioManager`) or while the Camera app is open.
  - **Custom Trigger Cooldown:** Adjustable debounce interval (`400 / 600 / 800 / 1000 ms`).
- **Reboot Guidance Prompts:** Built-in pop-up reminder recommending a device reboot after changing critical system-level options (such as toggling module state or switching the target payment Activity/Shortcut) to ensure all hooks apply cleanly.

---

## Menu & Settings Overview
1. **Language / Язык (`Auto / Русский / English`):** Switch UI language instantly regardless of system firmware language.
2. **Enable Module:** Master switch to enable or disable power-button interception.
3. **Work on Locked / Off Screen:** Wakes the display (`PowerManager.wakeUp`), invokes the native system keyguard prompt (`IWindowManager.dismissKeyguard`), and opens your wallet immediately upon unlock (`ACTION_USER_PRESENT`). Disable to restrict triggering to unlocked screen only.
4. **Haptic Feedback:** Delivers a crisp tactile pulse (`VibrationEffect.createOneShot`) upon trigger and again when the payment card opens after unlocking.
5. **Auto-Enable NFC & Auto-Off Timer:** Turns NFC on when triggered and schedules automatic turn-off (`Off / 1 min / 2 min / 5 min`).
6. **Smart Protection (Pocket / Calls / Camera / Cooldown):** Prevents accidental pocket triggers, respects active calls and camera usage, and lets you tune double-press timing.
7. **Target Payment Activity / Wallet:** Auto-scans installed NFC/banking payment Activities and system App Shortcuts, supports manual `package/activity` entry, or resets back to **Google Wallet Quick Pay**.

---

## Technical Implementation (How It Works)
Quick Pay hooks power-button shortcut handlers inside `system_server` (`android`) and synchronizes user preferences via **New XSharedPreferences (LSPosed API 93+)**:

| Hook / Component | Function |
| :--- | :--- |
| `MiuiSingleKeyRule` / `PowerKeyRule` | Intercepts `getFunction("double_click_power_key")` on HyperOS to bind the custom wallet action |
| `ShortCutActionsUtils.triggerFunction` | Intercepts the triggered shortcut action inside `system_server` and launches the selected payment target |
| `PhoneWindowManager` / `MiuiPhoneWindowManager` | Hooks `powerPress` for AOSP & fallback double-press power button compatibility |
| `ShortcutManager` / `LauncherApps` | Resolves and launches selected banking/wallet system **App Shortcuts** (`shortcut:pkg/id`) directly from `system_server` |
| `NfcAdapter` & `SensorManager` | Enables NFC on demand inside `system_server` and checks `TYPE_PROXIMITY` before waking a locked screen |
| `New XSharedPreferences` | Shares settings (`MODE_WORLD_READABLE`) from `SettingsActivity` to `system_server` safely without background services |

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
1. Download the unified APK (`QuickPay-v1.1.apk` / `app-release.apk`) from [**GitHub Releases**](https://github.com/MrSamAgm/QuickWallet/releases/tag/v1.1) or [**LSPosed Repo Releases**](https:/github.com/Xposed-Modules-Repo/io.github.mrsamagm.quickwallet/releases/tag/2-1.1
2. Install the APK.
3. Open **LSPosed Manager** -> **Modules** -> enable **Quick Pay** and make sure **System Framework (`android`)** is selected in the scope.
4. **Reboot your device.**
5. Tap the **Settings** icon next to **Quick Pay** in **LSPosed Manager** to configure your payment Activity/Shortcut, NFC automation, and protection options. *(A reboot is recommended after changing critical options so all changes take full effect).*

---

## Описание на русском

LSPosed-модуль со встроенным графическим интерфейсом настроек для быстрого запуска **Google Кошелька (Google Wallet)** (`PresentationModeActivity`), **любого банковского / NFC-приложения оплаты** или системного ярлыка (**App Shortcut**) двойным нажатием кнопки питания на прошивках **Xiaomi HyperOS (Global / CN)** — по аналогии с Apple Pay на iOS или Google Pixel.

> **О форке:** Независимый форк модуля [Gnayoah/QuickWallet](https://github.com/Gnayoah/QuickWallet)) (изначально созданного для китайского Mi Wallet). Переведён на собственный пакет (`io.github.mrsamagm.quickwallet`) для отсутствия конфликтов с оригиналом, адаптирован под глобальные и китайские прошивки HyperOS, а в версии **v1.1** получил масштабное обновление: **две прежние сборки объединены в один универсальный APK** с полноценным GUI, автоуправлением NFC, защитой в кармане, умным поиском платёжных Activity и поддержкой системных ярлыков (App Shortcuts).

### Что нового в v1.1 (Главные нововведения):
- **Единый универсальный APK (2-в-1):** Две отдельные сборки из версии 1.0 (`Blocked Screen` и `Unlocked Only`) **объединены в один общий APK-файл**. Режим работы на заблокированном экране теперь переключается одним тумблером в настройках без переустановки модуля.
- **Графический интерфейс настроек (`SettingsActivity`):** Открывается по нажатию на шестерёнку напротив модуля в **LSPosed Manager** и не засоряет рабочий стол лишним ярлыком. Поддерживает автоматическую тему **День / Ночь** и встроенный переключатель языка (**Auto / Русский / English**).
- **Умный автопоиск платёжных Activity и системных ярлыков (App Shortcuts):** Автоматически определяет **Google Кошелёк** (быстрый экран оплаты `PresentationModeActivity`), любые установленные и **новые NFC-кошельки (HCE) и банковские приложения** (сканирует HCE-сервисы, ключевые слова оплаты и внутренние экспортируемые Activity вроде `.PayActivity` / `.NfcActivity`), а также системные ярлыки быстрого действия (**App Shortcuts**, например «Оплата по QR»). Доступен и ручной ввод `пакет/активити`.
- **Автоматическое включение и выключение NFC:** При двойном нажатии кнопки питания модуль может сам включить выключенный NFC и автоматически выключит его через заданный таймер (`Выкл / 1 мин / 2 мин / 5 мин`).
- **Умная защита от ложных срабатываний:**
  - **Защита в кармане:** опрос датчика приближения (`Sensor.TYPE_PROXIMITY`) при выключенном экране — телефон не разблокируется и не откроет кошелёк в кармане или сумке.
  - **Исключения (звонки и камера):** перехват автоматически отключается во время телефонного или интернет-звонка, а также когда открыта камера.
  - **Настройка тайминга антидребезга:** выбор интервала между срабатываниями (`400 / 600 / 800 / 1000 мс`).
- **Напоминание о перезагрузке:** при изменении критических параметров (переключении активности модуля или выборе новой Activity/ярлыка оплаты) появляется всплывающее окно с рекомендацией перезагрузить устройство, чтобы изменения гарантированно вступили в силу.

### Описание пунктов меню настроек:
1. **Language / Язык (`Auto / Русский / English`):** Мгновенное переключение языка интерфейса модуля независимо от языка прошивки.
2. **Включить модуль:** Главный переключатель перехвата двойного нажатия кнопки питания.
3. **Работать на заблокированном / выключенном экране:** Пробуждает дисплей (`PowerManager.wakeUp`), вызывает системный запрос разблокировки (отпечаток пальца / ПИН-код) и сразу после разблокировки открывает экран оплаты. Если отключить — срабатывает только при разблокированном экране.


4. **Виброотклик:** Короткий тактильный импульс при двойном нажатии и повторный отклик при открытии кошелька после разблокировки.
5. **Авто-включение NFC и таймер выключения:** Включает NFC при запуске оплаты и выключает его обратно через `1 / 2 / 5 минут` (если до нажатия NFC был выключен).
6. **Умная защита (карман / звонки / камера / интервал):** Защита от случайных нажатий в кармане, исключение во время разговора или съёмки на камеру и настройка задержки срабатывания.
7. **Activity оплаты / кошелёк:** Выбор платёжного приложения, конкретной Activity оплаты или системного ярлыка App Shortcut из списка, ручной ввод `пакет/активити` или сброс на быструю оплату **Google Кошелька**.

### Как работает перехват (Техническая реализация):
Модуль внедряется в системный процесс `system_server` (`android`) и получает настройки напрямую через **New XSharedPreferences (LSPosed API 93+)** без фоновых служб и лишней нагрузки на батарею:
- **`MiuiSingleKeyRule` / `PowerKeyRule`:** перехватывает `getFunction("double_click_power_key")` в HyperOS и назначает действие вызова кошелька.
- **`ShortCutActionsUtils.triggerFunction`:** перехватывает выполнение системного действия и запускает выбранную Activity оплаты поверх окон.
- **`PhoneWindowManager` / `MiuiPhoneWindowManager`:** хук метода `powerPress` для резервной совместимости со стандартной обработкой двойного нажатия AOSP/MIUI.
- **`ShortcutManager` и `LauncherApps`:** извлечение и прямой запуск системных ярлыков быстрого действия (**App Shortcuts**) из контекста `system_server`.
- **`NfcAdapter` и `SensorManager`:** системное включение/выключение NFC и проверка датчика приближения перед пробуждением экрана.

### Протестировано на устройствах:
- **Xiaomi MIX Fold 3 (CN)** — HyperOS `OS3.0.304.0.WMVCNXM` (Android 16)
- **Xiaomi 17T (Global)** — HyperOS `OS3.0.309.0.WPTMIXM`

### Установка и настройка:
1. Скачайте единый APK во вкладке [**GitHub Releases**][(https://github.com/MrSamAgm/QuickWallet/releases/tag/v1.1)) или [**LSPosed Repo Releases**](https://github.com).
2. Установите APK, откройте **LSPosed Manager** -> **Модули**, активируйте **Quick Pay** и убедитесь, что в области действия отмечена **Система Android (`android`)**.
3. **Перезагрузите смартфон.**
4. Нажмите на иконку **Настроек (шестерёнку)** напротив модуля **Quick Pay** в **LSPosed Manager**, выберите нужную Activity или ярлык оплаты и настройте параметры под себя. *(После смены цели оплаты или переключения активности модуля рекомендуется перезагрузить устройство, чтобы все изменения точно вступили в силу).*

