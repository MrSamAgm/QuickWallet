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
    public static final String KEY_AUTO_NFC = "auto_nfc_enabled";
    public static final String KEY_NFC_TIMEOUT = "nfc_off_timeout_sec";
    public static final String KEY_POCKET_GUARD = "pocket_guard_enabled";
    public static final String KEY_IGNORE_CALL_CAMERA = "ignore_call_camera";
    public static final String KEY_DEBOUNCE_MS = "debounce_ms";
    public static final String KEY_TARGET_PKG = "target_package";
    public static final String KEY_APP_LANG = "app_language";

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
            wavePaint.setStrokeWidth(3.0f);
        }

        @Override
        public void draw(Canvas canvas) {
            int w = getBounds().width();
            int h = getBounds().height();
            if (w <= 0 || h <= 0) return;

            int topColor = isDark ? Color.parseColor("#0D131A") : Color.parseColor("#EEF5FD");
            int bottomColor = isDark ? Color.parseColor("#162333") : Color.parseColor("#DCEBFA");
            bgPaint.setShader(new LinearGradient(0, 0, w, h, topColor, bottomColor, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, bgPaint);

            float maxRadius = (float) Math.hypot(w, h) * 1.15f;
            float step = Math.min(w, h) * 0.12f;
            if (step < 40f) step = 40f;

            float cx1 = w * 0.85f;
            float cy1 = h * 0.82f;
            for (float r = step; r <= maxRadius; r += step) {
                float alphaRatio = Math.max(0.05f, 1.0f - (r / maxRadius));
                int alpha = Math.round((isDark ? 36 : 46) * alphaRatio);
                wavePaint.setColor(isDark ? Color.argb(alpha, 90, 175, 255) : Color.argb(alpha, 25, 118, 210));
                canvas.drawCircle(cx1, cy1, r, wavePaint);
            }

            float cx2 = w * 0.15f;
            float cy2 = h * 0.18f;
            for (float r = step * 1.2f; r <= maxRadius * 0.85f; r += step * 1.35f) {
                float alphaRatio = Math.max(0.04f, 1.0f - (r / (maxRadius * 0.85f)));
                int alpha = Math.round((isDark ? 26 : 34) * alphaRatio);
                wavePaint.setColor(isDark ? Color.argb(alpha, 64, 196, 255) : Color.argb(alpha, 2, 136, 209));
                canvas.drawCircle(cx2, cy2, r, wavePaint);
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

        boolean isDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        setTheme(isDark ? android.R.style.Theme_DeviceDefault : android.R.style.Theme_DeviceDefault_Light);

        super.onCreate(savedInstanceState);

        Window window = getWindow();
        if (window != null) {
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

        int primaryText = isDark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
        int secondaryText = isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
        int cardBgColor = isDark ? Color.parseColor("#CC1E2631") : Color.parseColor("#E6FFFFFF");
        int cardStrokeColor = isDark ? Color.parseColor("#3364748B") : Color.parseColor("#221976D2");
        int dividerColor = isDark ? Color.parseColor("#2694A3B8") : Color.parseColor("#1F64748B");

        String savedLang = prefs.getString(KEY_APP_LANG, "auto");
        boolean isRu = "ru".equals(savedLang)
                || ("auto".equals(savedLang) && "ru".equalsIgnoreCase(Locale.getDefault().getLanguage()));

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setFitsSystemWindows(true);
        scrollView.setBackground(new PayWaveBackgroundDrawable(isDark));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        int pad = dp(18);
        root.setPadding(pad, dp(84), pad, dp(28));
        scrollView.addView(root);

        TextView titleView = new TextView(this);
        titleView.setText(isRu ? "Настройки" : "Settings");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(primaryText);
        root.addView(titleView);

        if (!isXposedActive) {
            TextView statusView = new TextView(this);
            statusView.setText(isRu
                    ? "Модуль не активен! Включите его в LSPosed и перезагрузите устройство."
                    : "Module is not active! Enable it in LSPosed and reboot.");
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            statusView.setTextColor(isDark ? Color.parseColor("#FCA5A5") : Color.parseColor("#C62828"));
            statusView.setPadding(0, dp(8), 0, dp(12));
            root.addView(statusView);
        } else {
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)));
            root.addView(spacer);
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(16));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(cardBgColor);
        cardBg.setCornerRadius(dp(20));
        cardBg.setStroke(dp(1), cardStrokeColor);
        card.setBackground(cardBg);
        root.addView(card);

        // 1. Язык
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(4), 0, dp(8));

        TextView langLabel = new TextView(this);
        langLabel.setText("Language / Язык");
        langLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        langLabel.setTypeface(null, Typeface.BOLD);
        langLabel.setTextColor(primaryText);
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
        card.addView(langRow);

        addDivider(card, dividerColor);

        // 2. Включение модуля (требует перезагрузки)
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> {
                    prefs.edit().putBoolean(KEY_ENABLED, checked).apply();
                    showRebootRequiredDialog(isRu);
                });

        addDivider(card, dividerColor);

        // 3. Работа на заблокированном экране
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(card, dividerColor);

        // 4. Авто-включение NFC
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Автоматически включать NFC" : "Auto-enable NFC",
                isRu ? "Включать NFC при двойном нажатии кнопки питания" : "Turn on NFC when double-pressing power button",
                prefs.getBoolean(KEY_AUTO_NFC, false),
                checked -> saveBool(KEY_AUTO_NFC, checked, isRu));

        // Таймер авто-выключения NFC
        LinearLayout nfcTimerRow = new LinearLayout(this);
        nfcTimerRow.setOrientation(LinearLayout.HORIZONTAL);
        nfcTimerRow.setGravity(Gravity.CENTER_VERTICAL);
        nfcTimerRow.setPadding(0, dp(4), 0, dp(8));

        TextView nfcTimerLabel = new TextView(this);
        nfcTimerLabel.setText(isRu ? "Выключать NFC автоматически" : "Auto-disable NFC after");
        nfcTimerLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        nfcTimerLabel.setTextColor(secondaryText);
        nfcTimerLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nfcTimerRow.addView(nfcTimerLabel);

        TextView nfcTimerPill = new TextView(this);
        int curTimeout = prefs.getInt(KEY_NFC_TIMEOUT, 120);
        nfcTimerPill.setText(formatTimeoutLabel(curTimeout, isRu));
        nfcTimerPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        nfcTimerPill.setTypeface(null, Typeface.BOLD);
        nfcTimerPill.setTextColor(isDark ? Color.parseColor("#90CAF9") : Color.parseColor("#1565C0"));
        nfcTimerPill.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable subPillBg = new GradientDrawable();
        subPillBg.setColor(isDark ? Color.parseColor("#26384D") : Color.parseColor("#E3F2FD"));
        subPillBg.setCornerRadius(dp(14));
        nfcTimerPill.setBackground(subPillBg);
        nfcTimerRow.addView(nfcTimerPill);

        nfcTimerRow.setOnClickListener(v -> showNfcTimeoutDialog(nfcTimerPill, isRu));
        card.addView(nfcTimerRow);

        addDivider(card, dividerColor);

        // 5. Виброотклик
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        addDivider(card, dividerColor);

        // 6. Защита в кармане
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Блокировка в кармане" : "Pocket protection",
                isRu ? "Проверять датчик приближения при выключенном экране" : "Check proximity sensor when screen is off",
                prefs.getBoolean(KEY_POCKET_GUARD, true),
                checked -> saveBool(KEY_POCKET_GUARD, checked, isRu));

        addDivider(card, dividerColor);

        // 7. Исключения (камера и звонок)
        addSwitchRow(card, primaryText, secondaryText,
                isRu ? "Не перехватывать в камере и при звонке" : "Ignore during camera & phone call",
                isRu ? "Пропускать двойное нажатие во время разговора или съёмки" : "Skip trigger while in a call or camera app",
                prefs.getBoolean(KEY_IGNORE_CALL_CAMERA, true),
                checked -> saveBool(KEY_IGNORE_CALL_CAMERA, checked, isRu));

        addDivider(card, dividerColor);

        // 8. Задержка / антидребезг
        LinearLayout debounceRow = new LinearLayout(this);
        debounceRow.setOrientation(LinearLayout.HORIZONTAL);
        debounceRow.setGravity(Gravity.CENTER_VERTICAL);
        debounceRow.setPadding(0, dp(6), 0, dp(8));

        TextView debounceLabel = new TextView(this);
        debounceLabel.setText(isRu ? "Интервал защиты от повторного нажатия" : "Trigger cooldown / debounce");
        debounceLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        debounceLabel.setTypeface(null, Typeface.BOLD);
        debounceLabel.setTextColor(primaryText);
        debounceLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        debounceRow.addView(debounceLabel);

        TextView debouncePill = new TextView(this);
        int curDebounce = prefs.getInt(KEY_DEBOUNCE_MS, 800);
        debouncePill.setText(curDebounce + (isRu ? " мс" : " ms"));
        debouncePill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        debouncePill.setTypeface(null, Typeface.BOLD);
        debouncePill.setTextColor(isDark ? Color.parseColor("#90CAF9") : Color.parseColor("#1565C0"));
        debouncePill.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable debPillBg = new GradientDrawable();
        debPillBg.setColor(isDark ? Color.parseColor("#26384D") : Color.parseColor("#E3F2FD"));
        debPillBg.setCornerRadius(dp(14));
        debouncePill.setBackground(debPillBg);
        debounceRow.addView(debouncePill);

        debounceRow.setOnClickListener(v -> showDebounceDialog(debouncePill, isRu));
        card.addView(debounceRow);

        addDivider(card, dividerColor);

        // 9. Выбор Activity оплаты
        TextView appTitle = new TextView(this);
        appTitle.setText(isRu ? "Activity оплаты / кошелёк" : "Payment activity / wallet");
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setTextColor(primaryText);
        appTitle.setPadding(0, dp(8), 0, dp(4));
        card.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentAppView.setTextColor(secondaryText);
        currentAppView.setPadding(0, 0, 0, dp(12));
        updateTargetLabel(currentAppView, prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET));
        card.addView(currentAppView);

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
            showRebootRequiredDialog(isRu);
        });
        btnRow.addView(resetBtn);

        card.addView(btnRow);
        setContentView(scrollView);
    }

    private void showRebootRequiredDialog(boolean isRu) {
        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Требуется перезагрузка" : "Reboot required")
                .setMessage(isRu
                        ? "Чтобы изменения выбранной Activity оплаты или состояния модуля гарантированно вступили в силу в системе, перезагрузите устройство."
                        : "Please reboot your device so that changes to the selected payment Activity or module state take full effect.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String formatTimeoutLabel(int sec, boolean isRu) {
        if (sec <= 0) return isRu ? "Не выключать" : "Never";
        int min = sec / 60;
        return isRu ? (min + " мин") : (min + " min");
    }

    private void showNfcTimeoutDialog(TextView pill, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"Не выключать", "Через 1 минуту", "Через 2 минуты", "Через 5 минут"}
                : new String[]{"Never", "After 1 minute", "After 2 minutes", "After 5 minutes"};
        int[] values = {0, 60, 120, 300};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Автовыключение NFC" : "Auto-disable NFC")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_NFC_TIMEOUT, values[which]).apply();
                    pill.setText(formatTimeoutLabel(values[which], isRu));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showDebounceDialog(TextView pill, boolean isRu) {
        String[] labels = {"400 ms", "600 ms", "800 ms", "1000 ms"};
        int[] values = {400, 600, 800, 1000};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Интервал между срабатываниями" : "Trigger cooldown")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_DEBOUNCE_MS, values[which]).apply();
                    pill.setText(values[which] + (isRu ? " мс" : " ms"));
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
        if (target == null || target.isEmpty()) {
            target = DEFAULT_WALLET_TARGET;
        }
        String nl = System.getProperty("line.separator");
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

    private boolean matchesPaymentKeyword(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        String[] keys = {
                "pay", "wallet", "bank", "card", "nfc", "sbp", "money", "cash",
                "fintech", "birbank", "leobank", "m10", "kaspi", "mirpay", "yoo",
                "tinkoff", "sber", "alfa", "vtb", "ozon", "raiffeisen", "gazprom",
                "банк", "кошелек", "кошелёк", "оплата", "карт", "деньги", "сбп"
        };
        for (String k : keys) {
            if (lower.contains(k)) return true;
        }
        return false;
    }

    private boolean isPaymentActivityName(String className) {
        String lower = className.toLowerCase(Locale.ROOT);
        String[] actKeys = {
                "pay", "nfc", "wallet", "qr", "scan", "card", "pos", "checkout", "quick", "pmode", "tap"
        };
        for (String k : actKeys) {
            if (lower.contains(k)) return true;
        }
        return false;
    }

    private List<PayActivityEntry> loadPaymentActivities(boolean isRu) {
        PackageManager pm = getPackageManager();
        List<PayActivityEntry> result = new ArrayList<>();
        Set<String> seenTargets = new HashSet<>();

        // 1. Быстрая оплата Google Wallet
        addIfInstalled(pm, result, seenTargets,
                isRu ? "Google Кошелёк (быстрая оплата NFC)" : "Google Wallet (Quick NFC Pay)",
                DEFAULT_WALLET_PKG,
                "com.google.android.apps.wallet.pmode.PresentationModeActivity");

        // 2. Все приложения с NFC HCE сервисами (автоматически подхватывает новые NFC-кошельки)
        Intent hceIntent = new Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE");
        List<ResolveInfo> hceServices = pm.queryIntentServices(hceIntent, 0);
        Set<String> nfcPackages = new HashSet<>();
        for (ResolveInfo ri : hceServices) {
            if (ri.serviceInfo != null) {
                nfcPackages.add(ri.serviceInfo.packageName);
            }
        }

        // 3. Известные платёжные пакеты + авто-поиск банков/кошельков среди установленных приложений
        Set<String> candidatePkgs = new HashSet<>(nfcPackages);
        candidatePkgs.addAll(Arrays.asList(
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
                "az.unibank.leobank",
                "az.pashabank.m10",
                "az.abb.mobile",
                "kz.kaspi.mobile"
        ));

        Intent launcherQuery = new Intent(Intent.ACTION_MAIN, null);
        launcherQuery.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> launchables = pm.queryIntentActivities(launcherQuery, 0);
        for (ResolveInfo ri : launchables) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            String label = ri.loadLabel(pm).toString();
            if (!getPackageName().equals(pkg) && (matchesPaymentKeyword(pkg) || matchesPaymentKeyword(label))) {
                candidatePkgs.add(pkg);
            }
        }

        List<PayActivityEntry> dynamicEntries = new ArrayList<>();

        for (String pkg : candidatePkgs) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                String appName = pm.getApplicationLabel(ai).toString();
                Drawable icon = pm.getApplicationIcon(ai);
                String badge = nfcPackages.contains(pkg) ? " [NFC]" : "";

                // Добавляем главную Activity запуска приложения
                Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
                if (launchIntent != null && launchIntent.getComponent() != null) {
                    String mainAct = launchIntent.getComponent().getClassName();
                    String mainTarget = pkg + "/" + mainAct;
                    if (!seenTargets.contains(mainTarget)) {
                        seenTargets.add(mainTarget);
                        dynamicEntries.add(new PayActivityEntry(appName + badge, mainTarget, icon));
                    }
                }

                // Сканируем внутренние экспортируемые Activity оплаты (Pay / NFC / QR)
                try {
                    PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
                    if (pi.activities != null) {
                        int addedExtra = 0;
                        for (ActivityInfo actInfo : pi.activities) {
                            if (!actInfo.exported) continue;
                            if (isPaymentActivityName(actInfo.name)) {
                                String extraTarget = pkg + "/" + actInfo.name;
                                if (!seenTargets.contains(extraTarget)) {
                                    seenTargets.add(extraTarget);
                                    String shortName = actInfo.name.substring(actInfo.name.lastIndexOf('.') + 1);
                                    dynamicEntries.add(new PayActivityEntry(
                                            appName + " → " + shortName + badge,
                                            extraTarget,
                                            icon));
                                    addedExtra++;
                                    if (addedExtra >= 3) break;
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }

        Collections.sort(dynamicEntries, new Comparator<PayActivityEntry>() {
            @Override
            public int compare(PayActivityEntry a, PayActivityEntry b) {
                return a.title.compareToIgnoreCase(b.title);
            }
        });

        result.addAll(dynamicEntries);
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
        } catch (PackageManager.NameNotFoundException ignored) {
        }
    }

    private void showPaymentActivityPicker(TextView currentAppView, boolean isRu) {
        List<PayActivityEntry> allItems = loadPaymentActivities(isRu);
        List<PayActivityEntry> filteredItems = new ArrayList<>(allItems);
        String nl = System.getProperty("line.separator");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(4));

        EditText searchInput = new EditText(this);
        searchInput.setHint(isRu ? "Поиск банка, кошелька или Activity..." : "Search bank, wallet or Activity...");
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
                    targetTv.setText(entry.target.replace("/", "/" + nl));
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
            showRebootRequiredDialog(isRu);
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
                        showRebootRequiredDialog(isRu);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface OnToggleListener {
        void onToggle(boolean checked);
    }

    private void addSwitchRow(LinearLayout parent, int titleColor, int descColor,
                              String title, String desc, boolean initial, OnToggleListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginEnd(dp(12));
        textCol.setLayoutParams(textParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(titleColor);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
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
