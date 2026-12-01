package io.github.mrsamagm.quickwallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SettingsActivity extends Activity {

    public static final String PREFS_NAME = "quickwallet_prefs";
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
    public static final String KEY_DEBOUNCE_MS = "trigger_cooldown_ms";


    public static final String DEFAULT_WALLET_PKG = "com.google.android.apps.walletnfcrel";
    public static final String DEFAULT_WALLET_TARGET = "com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity";

    private SharedPreferences prefs;
    private boolean isXposedActive = false;

    private static class PayActivityEntry {
        final String title;
        final String target;
        final Drawable icon;

        PayActivityEntry(String title, String target, Drawable icon) {
            this.title = title;
            this.target = target;
            this.icon = icon;
        }
    }

    private static class PayWaveBackgroundDrawable extends Drawable {
        private final boolean isDark;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PayWaveBackgroundDrawable(boolean isDark) {
            this.isDark = isDark;
            wavePaint.setStyle(Paint.Style.STROKE);
            wavePaint.setStrokeWidth(3.5f);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;

            int topColor = isDark ? Color.parseColor("#0D131A") : Color.parseColor("#EEF4FB");
            int bottomColor = isDark ? Color.parseColor("#162230") : Color.parseColor("#DCE9F8");
            bgPaint.setShader(new LinearGradient(0, 0, w, h, topColor, bottomColor, Shader.TileMode.CLAMP));
            canvas.drawRect(b, bgPaint);

            int baseColor = isDark ? Color.parseColor("#4FC3F7") : Color.parseColor("#1976D2");
            float maxDist = (float) Math.hypot(w, h);
            float step = Math.min(w, h) * 0.14f;

            for (float r = step; r < maxDist; r += step) {
                int alpha = Math.max(10, (int) (36 * (1f - r / maxDist)));
                wavePaint.setColor(Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)));
                canvas.drawCircle(w * 0.85f, h * 0.18f, r, wavePaint);
                canvas.drawCircle(w * 0.15f, h * 0.82f, r * 0.9f, wavePaint);
            }
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    @SuppressLint("WorldReadableFiles")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            prefs = getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
            isXposedActive = true;
        } catch (SecurityException e) {
            prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            isXposedActive = false;
        }

        super.onCreate(savedInstanceState);

        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = (nightModeFlags == Configuration.UI_MODE_NIGHT_YES);

        Window window = getWindow();
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                if (!isDark) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                } else {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                }
                decor.setSystemUiVisibility(flags);
            }
        }

        String savedLang = prefs.getString(KEY_APP_LANG, "auto");
        boolean isRu = "ru".equals(savedLang)
                || ("auto".equals(savedLang) && "ru".equalsIgnoreCase(Locale.getDefault().getLanguage()));

        int primaryTextColor = isDark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
        int secondaryTextColor = isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
        int cardBgColor = isDark ? Color.parseColor("#CC1E293B") : Color.parseColor("#E6FFFFFF");
        int cardStrokeColor = isDark ? Color.parseColor("#334155") : Color.parseColor("#CBD5E1");
        int dividerColor = isDark ? Color.parseColor("#2694A3B8") : Color.parseColor("#2264748B");

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackground(new PayWaveBackgroundDrawable(isDark));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, dp(64), pad, dp(110));
        scrollView.addView(root);

        TextView titleView = new TextView(this);
        titleView.setText(isRu ? "Настройки" : "Settings");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(primaryTextColor);
        root.addView(titleView);

        if (!isXposedActive) {
            TextView statusView = new TextView(this);
            statusView.setText(isRu
                    ? "Модуль не активен! Включите его в LSPosed и перезагрузите устройство."
                    : "Module is not active! Enable it in LSPosed and reboot.");
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            statusView.setTextColor(Color.parseColor("#EF4444"));
            statusView.setPadding(0, dp(6), 0, dp(10));
            root.addView(statusView);
        } else {
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)));
            root.addView(spacer);
        }

        LinearLayout mainCard = createCard(cardBgColor, cardStrokeColor);
        root.addView(mainCard);

        // Язык
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(4), 0, dp(8));

        TextView langLabel = new TextView(this);
        langLabel.setText("Language / Язык");
        langLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        langLabel.setTypeface(null, Typeface.BOLD);
        langLabel.setTextColor(primaryTextColor);
        langLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        langRow.addView(langLabel);

        TextView langPill = new TextView(this);
        String langDisplay = "auto".equals(savedLang) ? "Auto" : ("ru".equals(savedLang) ? "Русский" : "English");
        langPill.setText(langDisplay);
        langPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        langPill.setTypeface(null, Typeface.BOLD);
        langPill.setTextColor(Color.WHITE);
        langPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.parseColor("#1976D2"));
        pillBg.setCornerRadius(dp(16));
        langPill.setBackground(pillBg);
        langRow.addView(langPill);

        langRow.setOnClickListener(v -> showLanguageDialog(isRu));
        mainCard.addView(langRow);

        addDivider(mainCard, dividerColor);

        // 1. Включение модуля
        addSwitchRow(mainCard,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                primaryTextColor, secondaryTextColor,
                checked -> {
                    prefs.edit().putBoolean(KEY_ENABLED, checked).apply();
                    showRebootNotice(isRu);
                });

        addDivider(mainCard, dividerColor);

        // 2. Работа на заблокированном экране
        addSwitchRow(mainCard,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(mainCard, dividerColor);

        // 3. Виброотклик
        addSwitchRow(mainCard,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        // Карточка NFC
        LinearLayout nfcCard = createCard(cardBgColor, cardStrokeColor);
        root.addView(nfcCard);

        addSwitchRow(nfcCard,
                isRu ? "Автоматически включать NFC" : "Auto-enable NFC",
                isRu ? "Включать NFC при двойном нажатии, если он выключен" : "Turn on NFC on double-press if currently disabled",
                prefs.getBoolean(KEY_AUTO_NFC, false),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_AUTO_NFC, checked, isRu));

        addDivider(nfcCard, dividerColor);

        LinearLayout timeoutRow = new LinearLayout(this);
        timeoutRow.setOrientation(LinearLayout.HORIZONTAL);
        timeoutRow.setGravity(Gravity.CENTER_VERTICAL);
        timeoutRow.setPadding(0, dp(6), 0, dp(4));

        TextView timeoutLabel = new TextView(this);
        timeoutLabel.setText(isRu ? "Автовыключение NFC" : "Auto-disable NFC");
        timeoutLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        timeoutLabel.setTypeface(null, Typeface.BOLD);
        timeoutLabel.setTextColor(primaryTextColor);
        timeoutLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        timeoutRow.addView(timeoutLabel);

        TextView timeoutValView = new TextView(this);
        int curTimeout = prefs.getInt(KEY_NFC_TIMEOUT, 120);
        timeoutValView.setText(formatTimeout(curTimeout, isRu));
        timeoutValView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        timeoutValView.setTextColor(Color.parseColor("#1976D2"));
        timeoutValView.setTypeface(null, Typeface.BOLD);
        timeoutRow.addView(timeoutValView);

        timeoutRow.setOnClickListener(v -> showNfcTimeoutDialog(timeoutValView, isRu));
        nfcCard.addView(timeoutRow);

        // Карточка умной фильтрации
        LinearLayout filterCard = createCard(cardBgColor, cardStrokeColor);
        root.addView(filterCard);

        addSwitchRow(filterCard,
                isRu ? "Блокировка в кармане" : "Pocket protection",
                isRu ? "Проверять датчик приближения при выключенном экране" : "Check proximity sensor when screen is off",
                prefs.getBoolean(KEY_POCKET_MODE, true),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_POCKET_MODE, checked, isRu));

        addDivider(filterCard, dividerColor);

        addSwitchRow(filterCard,
                isRu ? "Не срабатывать во время звонка" : "Ignore during phone call",
                isRu ? "Отключать перехват во время голосового вызова" : "Disable shortcut during active voice call",
                prefs.getBoolean(KEY_IGNORE_CALL, true),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_IGNORE_CALL, checked, isRu));

        addDivider(filterCard, dividerColor);

        addSwitchRow(filterCard,
                isRu ? "Не срабатывать в камере" : "Ignore when camera is open",
                isRu ? "Пропускать двойное нажатие, если открыта камера" : "Skip shortcut while camera app is in foreground",
                prefs.getBoolean(KEY_IGNORE_CAMERA, true),
                primaryTextColor, secondaryTextColor,
                checked -> saveBool(KEY_IGNORE_CAMERA, checked, isRu));

        addDivider(filterCard, dividerColor);

        LinearLayout cdRow = new LinearLayout(this);
        cdRow.setOrientation(LinearLayout.HORIZONTAL);
        cdRow.setGravity(Gravity.CENTER_VERTICAL);
        cdRow.setPadding(0, dp(6), 0, dp(4));

        TextView cdLabel = new TextView(this);
        cdLabel.setText(isRu ? "Задержка антидребезга" : "Trigger cooldown");
        cdLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        cdLabel.setTypeface(null, Typeface.BOLD);
        cdLabel.setTextColor(primaryTextColor);
        cdLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cdRow.addView(cdLabel);

        TextView cdValView = new TextView(this);
        int curCd = prefs.getInt(KEY_COOLDOWN_MS, 800);
        cdValView.setText(curCd + (isRu ? " мс" : " ms"));
        cdValView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cdValView.setTextColor(Color.parseColor("#1976D2"));
        cdValView.setTypeface(null, Typeface.BOLD);
        cdRow.addView(cdValView);

        cdRow.setOnClickListener(v -> showCooldownDialog(cdValView, isRu));
        filterCard.addView(cdRow);

        // Карточка выбора Activity оплаты
        LinearLayout payCard = createCard(cardBgColor, cardStrokeColor);
        root.addView(payCard);

        TextView appTitle = new TextView(this);
        appTitle.setText(isRu ? "Activity оплаты / кошелёк" : "Payment activity / wallet");
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setTextColor(primaryTextColor);
        appTitle.setPadding(0, dp(2), 0, dp(6));
        payCard.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentAppView.setTextColor(secondaryTextColor);
        currentAppView.setPadding(0, 0, 0, dp(12));
        updateTargetLabel(currentAppView, prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET));
        payCard.addView(currentAppView);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button selectBtn = new Button(this);
        selectBtn.setText(isRu ? "Выбрать оплату" : "Select payment");
        selectBtn.setOnClickListener(v -> showPaymentActivityPicker(currentAppView, isRu));
        btnRow.addView(selectBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText(isRu ? "Google Кошелёк" : "Google Wallet");
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        resetParams.setMarginStart(dp(8));
        resetBtn.setLayoutParams(resetParams);
        resetBtn.setOnClickListener(v -> {
            prefs.edit().putString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET).apply();
            updateTargetLabel(currentAppView, DEFAULT_WALLET_TARGET);
            showRebootNotice(isRu);
        });
        btnRow.addView(resetBtn);

        payCard.addView(btnRow);
        setContentView(scrollView);
    }

    private LinearLayout createCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(params);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(18));
        gd.setStroke(dp(1), strokeColor);
        card.setBackground(gd);
        return card;
    }

    private void showRebootNotice(boolean isRu) {
        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Требуется перезагрузка" : "Reboot recommended")
                .setMessage(isRu
                        ? "Чтобы изменение активности модуля или выбранной Activity оплаты гарантированно вступило в силу в системном процессе, перезагрузите устройство."
                        : "Please reboot your device so that changes to module state or target payment Activity take full effect in system_server.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String formatTimeout(int sec, boolean isRu) {
        if (sec <= 0) return isRu ? "Не выключать" : "Never";
        int min = sec / 60;
        return min + (isRu ? " мин" : " min");
    }

    private void showNfcTimeoutDialog(TextView targetView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"Не выключать", "Через 1 минуту", "Через 2 минуты", "Через 5 минут"}
                : new String[]{"Never", "After 1 minute", "After 2 minutes", "After 5 minutes"};
        int[] values = {0, 60, 120, 300};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Автовыключение NFC" : "Auto-disable NFC")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_NFC_TIMEOUT, values[which]).apply();
                    targetView.setText(formatTimeout(values[which], isRu));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showCooldownDialog(TextView targetView, boolean isRu) {
        String[] labels = {"400 ms", "600 ms", "800 ms", "1000 ms"};
        int[] values = {400, 600, 800, 1000};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Интервал антидребезга" : "Trigger cooldown")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_COOLDOWN_MS, values[which]).apply();
                    targetView.setText(values[which] + (isRu ? " мс" : " ms"));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showLanguageDialog(boolean isRu) {
        String[] labels = {
                isRu ? "Системный (Auto)" : "System (Auto)",
                "Русский",
                "English"
        };
        String[] codes = {"auto", "ru", "en"};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Язык интерфейса" : "Interface language")
                .setItems(labels, (dialog, which) -> {
                    prefs.edit().putString(KEY_APP_LANG, codes[which]).apply();
                    recreate();
                })
                .show();
    }

    private void saveBool(String key, boolean value, boolean isRu) {
        prefs.edit().putBoolean(key, value).apply();
        Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
    }

    private void updateTargetLabel(TextView view, String target) {
        String nl = System.getProperty("line.separator");
        if (target == null || target.isEmpty()) {
            target = DEFAULT_WALLET_TARGET;
        }
        String pkg = target;
        String act = "";
        int slash = target.indexOf('/');
        if (slash > 0) {
            pkg = target.substring(0, slash);
            act = target.substring(slash + 1);
        }
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            if (!act.isEmpty()) {
                String shortAct = act.substring(act.lastIndexOf('.') + 1);
                view.setText(label + " (" + shortAct + ")" + nl + target);
            } else {
                view.setText(label + nl + "(" + pkg + ")");
            }
        } catch (PackageManager.NameNotFoundException e) {
            view.setText(target);
        }
    }

    private List<PayActivityEntry> loadPaymentActivities(boolean isRu) {
        PackageManager pm = getPackageManager();
        List<PayActivityEntry> result = new ArrayList<>();
        Set<String> seenTargets = new HashSet<>();

        addIfInstalled(pm, result, seenTargets,
                isRu ? "Google Кошелёк (быстрая оплата NFC)" : "Google Wallet (Quick NFC Pay)",
                DEFAULT_WALLET_PKG,
                "com.google.android.apps.wallet.pmode.PresentationModeActivity");

        Intent hceIntent = new Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE");
        List<ResolveInfo> hceServices = pm.queryIntentServices(hceIntent, 0);
        Set<String> nfcPackages = new HashSet<>();
        for (ResolveInfo ri : hceServices) {
            if (ri.serviceInfo != null) {
                nfcPackages.add(ri.serviceInfo.packageName);
            }
        }

        Set<String> knownPayPkgs = new HashSet<>(Arrays.asList(
                "ru.nspk.mirpay",
                "ru.sbp.mobile",
                "ru.yoo.money",
                "com.samsung.android.spay",
                "com.mipay.wallet",
                "com.idamob.tinkoff.android",
                "ru.sberbankmobile",
                "ru.alfabank.mobile.android",
                "ru.vtb24.mobilebanking.android",
                "ru.ozon.fintech.finance",
                "ru.gazprombank.android.mobilebank.app",
                "com.openbank",
                "ru.raiffeisennews",
                "com.huawei.wallet",
                "com.paypal.android.p2pmobile",
                "com.revolut.revolut",
                "az.kapitalbank.mbanking",
                "az.iba.mobile",
                "az.unibank.mbanking",
                "com.pashabank.mobile",
                "az.leobank.app",
                "az.m10.app"
        ));

        String[] keywords = {"pay", "wallet", "bank", "card", "nfc", "sbp", "money", "cash", "кошелек", "банк", "оплата"};
        Set<String> candidatePkgs = new HashSet<>(nfcPackages);
        candidatePkgs.addAll(knownPayPkgs);

        List<ApplicationInfo> installedApps = pm.getInstalledApplications(0);
        for (ApplicationInfo ai : installedApps) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0 && !nfcPackages.contains(ai.packageName)) {
                continue;
            }
            String pkgLow = ai.packageName.toLowerCase(Locale.ROOT);
            String labelLow = pm.getApplicationLabel(ai).toString().toLowerCase(Locale.ROOT);
            for (String kw : keywords) {
                if (pkgLow.contains(kw) || labelLow.contains(kw)) {
                    candidatePkgs.add(ai.packageName);
                    break;
                }
            }
        }

        List<PayActivityEntry> dynamicList = new ArrayList<>();
        for (String pkg : candidatePkgs) {
            if (getPackageName().equals(pkg)) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                String appName = pm.getApplicationLabel(ai).toString();
                Drawable icon = pm.getApplicationIcon(ai);
                String tag = nfcPackages.contains(pkg) ? " [NFC]" : "";

                Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
                if (launchIntent != null && launchIntent.getComponent() != null) {
                    String actName = launchIntent.getComponent().getClassName();
                    String target = pkg + "/" + actName;
                    if (!seenTargets.contains(target)) {
                        seenTargets.add(target);
                        dynamicList.add(new PayActivityEntry(appName + tag, target, icon));
                    }
                }

                try {
                    PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
                    if (pi.activities != null) {
                        for (ActivityInfo actInfo : pi.activities) {
                            if (!actInfo.exported) continue;
                            String actLow = actInfo.name.toLowerCase(Locale.ROOT);
                            if (actLow.contains("pay") || actLow.contains("nfc") || actLow.contains("qr") || actLow.contains("wallet")) {
                                String target = pkg + "/" + actInfo.name;
                                if (!seenTargets.contains(target)) {
                                    seenTargets.add(target);
                                    String shortName = actInfo.name.substring(actInfo.name.lastIndexOf('.') + 1);
                                    dynamicList.add(new PayActivityEntry(appName + " • " + shortName, target, icon));
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            } catch (PackageManager.NameNotFoundException ignored) {}
        }

        Collections.sort(dynamicList, new Comparator<PayActivityEntry>() {
            @Override
            public int compare(PayActivityEntry a, PayActivityEntry b) {
                return a.title.compareToIgnoreCase(b.title);
            }
        });
        result.addAll(dynamicList);
        return result;
    }

    private void addIfInstalled(PackageManager pm, List<PayActivityEntry> list, Set<String> seen,
                                String title, String pkg, String activity) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            Drawable icon = pm.getApplicationIcon(ai);
            String target = pkg + "/" + activity;
            if (!seen.contains(target)) {
                seen.add(target);
                list.add(new PayActivityEntry(title, target, icon));
            }
        } catch (PackageManager.NameNotFoundException ignored) {}
    }

    private void showPaymentActivityPicker(TextView currentAppView, boolean isRu) {
        String nl = System.getProperty("line.separator");
        List<PayActivityEntry> allItems = loadPaymentActivities(isRu);
        List<PayActivityEntry> filteredItems = new ArrayList<>(allItems);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(4));

        EditText searchInput = new EditText(this);
        searchInput.setHint(isRu ? "Поиск банка или Activity..." : "Search bank or Activity...");
        searchInput.setSingleLine(true);
        container.addView(searchInput);

        if (allItems.isEmpty()) {
            TextView emptyHint = new TextView(this);
            emptyHint.setText(isRu
                    ? "Платёжные приложения не найдены. Выдайте разрешение «Получение списка установленных приложений» или введите пакет/активити вручную."
                    : "No payment apps found. Grant 'Get installed apps' permission or enter package/activity manually.");
            emptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            emptyHint.setPadding(0, dp(8), 0, dp(12));
            container.addView(emptyHint);
        }

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(330));
        listView.setLayoutParams(listParams);
        container.addView(listView);

        ArrayAdapter<PayActivityEntry> adapter = new ArrayAdapter<PayActivityEntry>(this, 0, filteredItems) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row;
                ImageView iconView;
                TextView titleTv;
                TextView targetTv;

                if (convertView == null) {
                    row = new LinearLayout(SettingsActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(4), dp(10), dp(4), dp(10));

                    iconView = new ImageView(SettingsActivity.this);
                    LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(36), dp(36));
                    iconParams.setMarginEnd(dp(12));
                    iconView.setLayoutParams(iconParams);
                    row.addView(iconView);

                    LinearLayout textCol = new LinearLayout(SettingsActivity.this);
                    textCol.setOrientation(LinearLayout.VERTICAL);
                    textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                    titleTv = new TextView(SettingsActivity.this);
                    titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                    titleTv.setTypeface(null, Typeface.BOLD);
                    textCol.addView(titleTv);

                    targetTv = new TextView(SettingsActivity.this);
                    targetTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                    targetTv.setAlpha(0.7f);
                    textCol.addView(targetTv);

                    row.addView(textCol);
                } else {
                    row = (LinearLayout) convertView;
                    iconView = (ImageView) row.getChildAt(0);
                    LinearLayout textCol = (LinearLayout) row.getChildAt(1);
                    titleTv = (TextView) textCol.getChildAt(0);
                    targetTv = (TextView) textCol.getChildAt(1);
                }

                PayActivityEntry entry = getItem(position);
                if (entry != null) {
                    iconView.setImageDrawable(entry.icon);
                    titleTv.setText(entry.title);
                    targetTv.setText(entry.target.replace("/", nl));
                }
                return row;
            }
        };
        listView.setAdapter(adapter);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().toLowerCase(Locale.ROOT).trim();
                filteredItems.clear();
                for (PayActivityEntry item : allItems) {
                    if (item.title.toLowerCase(Locale.ROOT).contains(q)
                            || item.target.toLowerCase(Locale.ROOT).contains(q)) {
                        filteredItems.add(item);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isRu ? "Выберите Activity оплаты" : "Choose payment Activity")
                .setView(container)
                .setNeutralButton(isRu ? "Ввести вручную" : "Enter manually", (d, w) -> showManualTargetDialog(currentAppView, isRu))
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            PayActivityEntry selected = filteredItems.get(position);
            prefs.edit().putString(KEY_TARGET_PKG, selected.target).apply();
            updateTargetLabel(currentAppView, selected.target);
            dialog.dismiss();
            showRebootNotice(isRu);
        });

        dialog.show();
    }

    private void showManualTargetDialog(TextView currentAppView, boolean isRu) {
        final EditText input = new EditText(this);
        input.setHint("com.package/.PayActivity");
        input.setSingleLine(true);
        input.setText(prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
        wrap.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Пакет или Пакет/Activity" : "Package or Package/Activity")
                .setView(wrap)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String val = input.getText().toString().trim();
                    if (!val.isEmpty()) {
                        prefs.edit().putString(KEY_TARGET_PKG, val).apply();
                        updateTargetLabel(currentAppView, val);
                        showRebootNotice(isRu);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface OnToggleListener {
        void onToggle(boolean checked);
    }

    private void addSwitchRow(LinearLayout parent, String title, String desc, boolean initial,
                              int titleColor, int descColor, OnToggleListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginEnd(dp(12));
        textCol.setLayoutParams(textParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(titleColor);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvDesc.setTextColor(descColor);
        tvDesc.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvDesc);

        Switch sw = new Switch(this);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> listener.onToggle(isChecked));

        row.addView(textCol);
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        parent.addView(row);
    }

    private void addDivider(LinearLayout parent, int color) {
        View divider = new View(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.setMargins(0, dp(6), 0, dp(6));
        divider.setLayoutParams(params);
        divider.setBackgroundColor(color);
        parent.addView(divider);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
