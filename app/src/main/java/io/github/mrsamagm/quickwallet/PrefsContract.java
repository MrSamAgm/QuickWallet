package io.github.mrsamagm.quickwallet;

import android.content.SharedPreferences;

public final class PrefsContract {

    private PrefsContract() {}

    public static final String MODULE_PKG = "io.github.mrsamagm.quickwallet";
    public static final String PREFS_NAME = "quickwallet_prefs";

    // Существующие ключи (полная совместимость с v1.1.1)
    public static final String KEY_ENABLED = "module_enabled";
    public static final String KEY_ALLOW_LOCKED = "allow_locked_screen";
    public static final String KEY_VIBRATE = "vibrate_enabled";
    public static final String KEY_TARGET_PKG = "target_package";
    public static final String KEY_APP_LANG = "app_language";

    public static final String KEY_AUTO_NFC = "auto_nfc_enabled";
    public static final String KEY_NFC_TIMEOUT = "auto_nfc_timeout_sec";
    public static final String KEY_POCKET_MODE = "pocket_mode_enabled";
    public static final String KEY_IGNORE_CALL = "ignore_during_call";
    public static final String KEY_IGNORE_CAMERA = "ignore_in_camera";
    public static final String KEY_COOLDOWN_MS = "trigger_cooldown_ms";

    // Новые ключи v1.2
    public static final String KEY_TARGET_UNLOCKED = "target_package_unlocked";
    public static final String VALUE_SAME_AS_LOCKED = "SAME_AS_LOCKED";

    public static final String KEY_SUPPRESS_CAMERA = "suppress_system_camera";
    public static final String KEY_BOOST_BRIGHTNESS = "boost_brightness_enabled";
    public static final String KEY_BRIGHTNESS_ONLY_UNLOCKED = "boost_brightness_only_unlocked";
    public static final String KEY_BRIGHTNESS_DURATION_SEC = "boost_brightness_duration_sec";

    // IPC (связь SettingsActivity <-> system_server)
    public static final String ACTION_PING_HOOK = "io.github.mrsamagm.quickwallet.ACTION_PING_HOOK";
    public static final String ACTION_TEST_LAUNCH = "io.github.mrsamagm.quickwallet.ACTION_TEST_LAUNCH";

    public static final String EXTRA_HOOK_ACTIVE = "hook_active";
    public static final String EXTRA_ACTIVE_HOOKS = "active_hooks";
    public static final String EXTRA_TEST_TARGET = "test_target";
    public static final String EXTRA_TEST_BOOST = "test_boost_brightness";

    public static final String DEFAULT_WALLET_PKG = "com.google.android.apps.walletnfcrel";
    public static final String DEFAULT_WALLET_TARGET =
            "com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity";

    public static String resolveTarget(SharedPreferences prefs, boolean isScreenLocked) {
        String lockedTarget = prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET);
        if (lockedTarget == null || lockedTarget.trim().isEmpty()) {
            lockedTarget = DEFAULT_WALLET_TARGET;
        }

        if (isScreenLocked) {
            return lockedTarget;
        }

        String unlockedTarget = prefs.getString(KEY_TARGET_UNLOCKED, VALUE_SAME_AS_LOCKED);
        if (unlockedTarget == null || unlockedTarget.trim().isEmpty()
                || VALUE_SAME_AS_LOCKED.equals(unlockedTarget)) {
            return lockedTarget;
        }
        return unlockedTarget;
    }
}
