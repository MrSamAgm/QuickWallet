package io.github.mrsamagm.quickwallet;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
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
            KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
            boolean isLocked = (km != null && km.isKeyguardLocked());
            boolean allowLocked = prefs.getBoolean(SettingsActivity.KEY_ALLOW_LOCKED, true);

            if (isLocked && !allowLocked) {
                return false;
            }

            long now = System.currentTimeMillis();
            if (now - lastLaunchTime < 800) return true;
            lastLaunchTime = now;

            triggerHaptic(context);

            if (!isLocked) {
                openTargetApp(context);
                return true;
            }

            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null && !pm.isInteractive()) {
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

            return true;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": launch failed " + t);
            return false;
        }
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

    private static void openTargetApp(Context context) {
        try {
            prefs.reload();
            String savedTarget = prefs.getString(SettingsActivity.KEY_TARGET_PKG, WALLET_PKG + "/" + WALLET_ACTIVITY);
            if (savedTarget == null || savedTarget.isEmpty()) {
                savedTarget = WALLET_PKG + "/" + WALLET_ACTIVITY;
            }

            String targetPkg = savedTarget;
            String targetActivity = null;
            int slashIdx = savedTarget.indexOf('/');
            if (slashIdx > 0) {
                targetPkg = savedTarget.substring(0, slashIdx).trim();
                targetActivity = savedTarget.substring(slashIdx + 1).trim();
                if (targetActivity.startsWith(".")) {
                    targetActivity = targetPkg + targetActivity;
                }
            }

            PackageManager pm = context.getPackageManager();
            Intent intent = null;
            int flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP;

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
