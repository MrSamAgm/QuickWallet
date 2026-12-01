package io.github.mrsamagm.quickwallet;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "QuickPay";
    private static final String MODULE_PKG = "io.github.mrsamagm.quickwallet";
    private static final String WALLET_PKG = "com.google.android.apps.walletnfcrel";
    private static final String WALLET_ACTIVITY = "com.google.android.apps.wallet.pmode.PresentationModeActivity";
    private static final String WALLET_ACTION = "com.google.android.apps.wallet.main.QUICKDRAW";
    private static final String KEY_DOUBLE_POWER = "double_click_power_key";
    private static final String FUNC_WALLET = "google_pay";

    private static final XSharedPreferences prefs =
            new XSharedPreferences(MODULE_PKG, SettingsActivity.PREFS_NAME);

    private static long lastLaunchTime = 0;
    private static BroadcastReceiver pendingUnlockReceiver = null;
    private static Runnable nfcDisableRunnable = null;
    private static boolean nfcTurnedOnByModule = false;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"android".equals(lpparam.packageName)) return;
        ClassLoader cl = lpparam.classLoader;
        hookKeyRule(cl);
        hookWalletAction(cl);
        hookAospPowerPress(cl);
    }

    private static boolean isModuleEnabled() {
        prefs.reload();
        return prefs.getBoolean(SettingsActivity.KEY_ENABLED, true);
    }

    private void hookKeyRule(ClassLoader cl) {
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (param.args != null && param.args.length > 0 && KEY_DOUBLE_POWER.equals(Array.get(param.args, 0))) {
                    if (isModuleEnabled()) {
                        param.setResult(FUNC_WALLET);
                    }
                }
            }
        };

        String[] names = {
                "com.android.server.policy.MiuiSingleKeyRule",
                "com.android.server.input.shortcut.singlekeyrule.PowerKeyRule"
        };
        for (String name : names) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;
            for (Method m : clazz.getDeclaredMethods()) {
                Class<?>[] types = m.getParameterTypes();
                if ("getFunction".equals(m.getName()) && types.length == 1 && Array.get(types, 0) == String.class) {
                    XposedBridge.hookMethod(m, hook);
                }
            }
        }
    }

    private void hookWalletAction(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists("com.miui.server.input.util.ShortCutActionsUtils", cl);
        if (clazz == null) return;
        for (Method m : clazz.getDeclaredMethods()) {
            if ("triggerFunction".equals(m.getName())) {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        for (Object arg : param.args) {
                            if (FUNC_WALLET.equals(arg)) {
                                if (!isModuleEnabled()) return;
                                if (launchWallet(param.thisObject)) param.setResult(Boolean.TRUE);
                                return;
                            }
                        }
                    }
                });
            }
        }
    }

    private void hookAospPowerPress(ClassLoader cl) {
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    for (Object arg : param.args) {
                        if (arg instanceof Integer && (Integer) arg == 2) {
                            if (!isModuleEnabled()) return;
                            if (launchWallet(param.thisObject)) param.setResult(null);
                            return;
                        }
                    }
                } catch (Throwable t) {
                    XposedBridge.log(TAG + ": powerPress error " + t);
                }
            }
        };
        String[] names = {
                "com.android.server.policy.PhoneWindowManager",
                "com.android.server.policy.MiuiPhoneWindowManager"
        };
        for (String name : names) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;
            for (Method m : clazz.getDeclaredMethods()) {
                if ("powerPress".equals(m.getName())) XposedBridge.hookMethod(m, hook);
            }
        }
    }

    private static boolean launchWallet(Object owner) {
        try {
            prefs.reload();
            if (!prefs.getBoolean(SettingsActivity.KEY_ENABLED, true)) {
                return false;
            }

            final Context context = (Context) XposedHelpers.getObjectField(owner, "mContext");

            if (prefs.getBoolean(SettingsActivity.KEY_IGNORE_CALL, true) && isInCall(context)) {
                return false;
            }

            if (prefs.getBoolean(SettingsActivity.KEY_IGNORE_CAMERA, true) && isCameraForeground(context)) {
                return false;
            }

            KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
            boolean isLocked = (km != null && km.isKeyguardLocked());
            boolean allowLocked = prefs.getBoolean(SettingsActivity.KEY_ALLOW_LOCKED, true);
            if (isLocked && !allowLocked) {
                return false;
            }

            int debounceMs = prefs.getInt(SettingsActivity.KEY_DEBOUNCE_MS, 800);
            long now = System.currentTimeMillis();
            if (now - lastLaunchTime < debounceMs) return true;
            lastLaunchTime = now;

            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            boolean isScreenOff = (pm != null && !pm.isInteractive());

            if (isScreenOff && prefs.getBoolean(SettingsActivity.KEY_POCKET_MODE, true)) {
                checkPocketAndProceed(context, pm, isLocked);
                return true;
            }

            proceedWithLaunch(context, pm, isLocked, isScreenOff);
            return true;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": launch failed " + t);
            return false;
        }
    }

    private static void checkPocketAndProceed(final Context context, final PowerManager pm, final boolean isLocked) {
        try {
            final SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            final Sensor prox = (sm != null) ? sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) : null;
            if (sm == null || prox == null) {
                proceedWithLaunch(context, pm, isLocked, true);
                return;
            }

            final Handler handler = new Handler(Looper.getMainLooper());
            final boolean[] finished = {false};
            final float maxRange = prox.getMaximumRange();

            final SensorEventListener listener = new SensorEventListener() {
                @Override
                public void onSensorChanged(SensorEvent event) {
                    if (finished[0]) return;
                    finished[0] = true;
                    sm.unregisterListener(this);
                    float val = event.values[0];
                    boolean isNear = (val < 5.0f && val < maxRange);
                    if (!isNear) {
                        proceedWithLaunch(context, pm, isLocked, true);
                    }
                }

                @Override
                public void onAccuracyChanged(Sensor sensor, int accuracy) {}
            };

            sm.registerListener(listener, prox, SensorManager.SENSOR_DELAY_FASTEST, handler);
            handler.postDelayed(() -> {
                if (!finished[0]) {
                    finished[0] = true;
                    sm.unregisterListener(listener);
                    proceedWithLaunch(context, pm, isLocked, true);
                }
            }, 140L);
        } catch (Throwable t) {
            proceedWithLaunch(context, pm, isLocked, true);
        }
    }

    private static void proceedWithLaunch(Context context, PowerManager pm, boolean isLocked, boolean isScreenOff) {
        handleAutoNfc(context);
        triggerHaptic(context);

        if (!isLocked) {
            openTargetApp(context);
            return;
        }

        if (pm != null && isScreenOff) {
            XposedHelpers.callMethod(pm, "wakeUp", SystemClock.uptimeMillis(), 1, "QuickPay");
        }

        registerUnlockListener(context);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                Class<?> wmg = XposedHelpers.findClass("android.view.WindowManagerGlobal", context.getClassLoader());
                Object wms = XposedHelpers.callStaticMethod(wmg, "getWindowManagerService");
                if (wms != null) {
                    XposedHelpers.callMethod(wms, "dismissKeyguard", new Object[]{null, null});
                }
            } catch (Throwable t) {
                XposedBridge.log(TAG + ": dismissKeyguard failed " + t);
            }
        }, 150);
    }

    private static void handleAutoNfc(final Context context) {
        try {
            prefs.reload();
            if (!prefs.getBoolean(SettingsActivity.KEY_AUTO_NFC, false)) return;

            final NfcAdapter nfc = NfcAdapter.getDefaultAdapter(context);
            if (nfc == null) return;

            if (!nfc.isEnabled()) {
                XposedHelpers.callMethod(nfc, "enable");
                nfcTurnedOnByModule = true;
            }

            int timeoutSec = prefs.getInt(SettingsActivity.KEY_NFC_TIMEOUT, 120);
            if (timeoutSec > 0 && nfcTurnedOnByModule) {
                final Handler handler = new Handler(Looper.getMainLooper());
                if (nfcDisableRunnable != null) {
                    handler.removeCallbacks(nfcDisableRunnable);
                }
                nfcDisableRunnable = () -> {
                    try {
                        if (nfcTurnedOnByModule && nfc.isEnabled()) {
                            XposedHelpers.callMethod(nfc, "disable");
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        nfcTurnedOnByModule = false;
                    }
                };
                handler.postDelayed(nfcDisableRunnable, timeoutSec * 1000L);
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": auto NFC error " + t);
        }
    }

    private static boolean isInCall(Context context) {
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return false;
            int mode = am.getMode();
            return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static boolean isCameraForeground(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return false;
            List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
            if (tasks != null && !tasks.isEmpty() && tasks.get(0).topActivity != null) {
                String pkg = tasks.get(0).topActivity.getPackageName().toLowerCase(Locale.ROOT);
                return pkg.contains("camera") || pkg.contains("cam");
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void triggerHaptic(Context context) {
        try {
            prefs.reload();
            if (!prefs.getBoolean(SettingsActivity.KEY_VIBRATE, true)) return;
            Vibrator vibrator = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) {
                    vibrator = vm.getDefaultVibrator();
                }
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(45L, 255));
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": haptic failed " + t);
        }
    }

    private static void registerUnlockListener(final Context context) {
        final Handler handler = new Handler(Looper.getMainLooper());
        if (pendingUnlockReceiver != null) {
            try { context.unregisterReceiver(pendingUnlockReceiver); } catch (Throwable ignored) {}
            pendingUnlockReceiver = null;
        }
        final BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
                    try { ctx.unregisterReceiver(this); } catch (Throwable ignored) {}
                    pendingUnlockReceiver = null;
                    triggerHaptic(ctx);
                    openTargetApp(ctx);
                }
            }
        };
        pendingUnlockReceiver = receiver;
        context.registerReceiver(receiver, new IntentFilter(Intent.ACTION_USER_PRESENT));
        handler.postDelayed(() -> {
            if (pendingUnlockReceiver == receiver) {
                try { context.unregisterReceiver(receiver); } catch (Throwable ignored) {}
                pendingUnlockReceiver = null;
            }
        }, 15000L);
    }

    private static Intent resolveShortcutIntent(Context context, String pkg, String shortcutId) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                ShortcutManager sm = (ShortcutManager) context.getSystemService(Context.SHORTCUT_SERVICE);
                if (sm != null) {
                    List<ShortcutInfo> dynamic = sm.getDynamicShortcuts();
                    if (dynamic != null) {
                        for (ShortcutInfo si : dynamic) {
                            if (pkg.equals(si.getPackage()) && shortcutId.equals(si.getId()) && si.getIntent() != null) {
                                return new Intent(si.getIntent());
                            }
                        }
                    }
                    List<ShortcutInfo> manifest = sm.getManifestShortcuts();
                    if (manifest != null) {
                        for (ShortcutInfo si : manifest) {
                            if (pkg.equals(si.getPackage()) && shortcutId.equals(si.getId()) && si.getIntent() != null) {
                                return new Intent(si.getIntent());
                            }
                        }
                    }
                    List<ShortcutInfo> pinned = sm.getPinnedShortcuts();
                    if (pinned != null) {
                        for (ShortcutInfo si : pinned) {
                            if (pkg.equals(si.getPackage()) && shortcutId.equals(si.getId()) && si.getIntent() != null) {
                                return new Intent(si.getIntent());
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": resolveShortcutIntent failed " + t);
        }
        return null;
    }

    private static void openTargetApp(Context context) {
        try {
            prefs.reload();
            String savedTarget = prefs.getString(SettingsActivity.KEY_TARGET_PKG, WALLET_PKG + "/" + WALLET_ACTIVITY);
            if (savedTarget == null || savedTarget.isEmpty()) {
                savedTarget = WALLET_PKG + "/" + WALLET_ACTIVITY;
            }

            PackageManager pm = context.getPackageManager();
            Intent intent = null;
            int flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP;
            String targetPkg = savedTarget;

            if (savedTarget.startsWith("shortcut:")) {
                String rest = savedTarget.substring("shortcut:".length());
                int slash = rest.indexOf('/');
                if (slash > 0) {
                    targetPkg = rest.substring(0, slash).trim();
                    String shortcutId = rest.substring(slash + 1).trim();
                    intent = resolveShortcutIntent(context, targetPkg, shortcutId);
                }
            } else {
                String targetActivity = null;
                int slashIdx = savedTarget.indexOf('/');
                if (slashIdx > 0) {
                    targetPkg = savedTarget.substring(0, slashIdx).trim();
                    targetActivity = savedTarget.substring(slashIdx + 1).trim();
                    if (targetActivity.startsWith(".")) {
                        targetActivity = targetPkg + targetActivity;
                    }
                }

                if (WALLET_PKG.equals(targetPkg) && (targetActivity == null || WALLET_ACTIVITY.equals(targetActivity))) {
                    Intent quickDraw = new Intent(WALLET_ACTION).setClassName(WALLET_PKG, WALLET_ACTIVITY);
                    if (pm.resolveActivity(quickDraw, 0) != null) {
                        intent = quickDraw;
                    }
                } else if (targetActivity != null && !targetActivity.isEmpty()) {
                    Intent customAct = new Intent().setClassName(targetPkg, targetActivity);
                    if (pm.resolveActivity(customAct, 0) != null) {
                        intent = customAct;
                    }
                }
            }

            if (intent == null) {
                intent = pm.getLaunchIntentForPackage(targetPkg);
                flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED;
            }
            if (intent == null) return;

            intent.addFlags(flags);
            UserHandle user = UserHandle.getUserHandleForUid(-2);
            XposedHelpers.callMethod(context, "startActivityAsUser", intent, user);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": openTargetApp failed " + t);
        }
    }
}
