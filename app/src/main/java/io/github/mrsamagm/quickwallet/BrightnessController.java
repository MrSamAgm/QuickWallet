package io.github.mrsamagm.quickwallet;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import de.robv.android.xposed.XposedBridge;

public final class BrightnessController {

    private static final String TAG = "QuickPay";
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static boolean isBoosted = false;
    private static int savedBrightnessMode = Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
    private static int savedBrightness = 128;
    private static int savedScreenTimeout = 30000;

    private static Runnable restoreRunnable = null;
    private static BroadcastReceiver screenOffReceiver = null;

    private BrightnessController() {}

    public static void boostTemporarily(final Context context, int durationSec) {
        if (context == null || durationSec <= 0) return;

        mainHandler.post(() -> {
            try {
                final ContentResolver cr = context.getContentResolver();

                // Сохраняем исходные настройки только если буст ещё не активен
                if (!isBoosted) {
                    savedBrightnessMode = Settings.System.getInt(
                            cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
                    savedBrightness = Settings.System.getInt(
                            cr, Settings.System.SCREEN_BRIGHTNESS, 128);
                    savedScreenTimeout = Settings.System.getInt(
                            cr, Settings.System.SCREEN_OFF_TIMEOUT, 30000);
                    isBoosted = true;
                }

                // Переводим в ручной режим, ставим 100% яркости и минимум 60 сек до засыпания
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, 255);
                if (savedScreenTimeout < 60000) {
                    Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60000);
                }

                registerScreenOffListener(context);

                if (restoreRunnable != null) {
                    mainHandler.removeCallbacks(restoreRunnable);
                }
                restoreRunnable = () -> restoreNow(context);
                mainHandler.postDelayed(restoreRunnable, durationSec * 1000L);
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": BrightnessController boost failed: " + t);
            }
        });
    }

    public static void restoreNow(final Context context) {
        mainHandler.post(() -> {
            if (!isBoosted || context == null) return;
            try {
                if (restoreRunnable != null) {
                    mainHandler.removeCallbacks(restoreRunnable);
                    restoreRunnable = null;
                }
                unregisterScreenOffListener(context);

                ContentResolver cr = context.getContentResolver();
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, savedBrightness);
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, savedBrightnessMode);
                Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, savedScreenTimeout);
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": BrightnessController restore failed: " + t);
            } finally {
                isBoosted = false;
            }
        });
    }

    private static void registerScreenOffListener(final Context context) {
        if (screenOffReceiver != null) return;
        try {
            final Context appCtx = context.getApplicationContext() != null
                    ? context.getApplicationContext() : context;
            screenOffReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                        restoreNow(appCtx);
                    }
                }
            };
            appCtx.registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        } catch (Throwable ignored) {
        }
    }

    private static void unregisterScreenOffListener(Context context) {
        if (screenOffReceiver == null) return;
        try {
            Context appCtx = context.getApplicationContext() != null
                    ? context.getApplicationContext() : context;
            appCtx.unregisterReceiver(screenOffReceiver);
        } catch (Throwable ignored) {
        } finally {
            screenOffReceiver = null;
        }
    }
}
