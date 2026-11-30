package io.github.mrsamagm.quickwallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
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
import android.os.Bundle;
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
    public static final String KEY_POCKET_MODE = "pocket_protection";
    public static final String KEY_IGNORE_CALL = "ignore_in_call";
    public static final String KEY_IGNORE_CAMERA = "ignore_in_camera";
    public static final String KEY_DEBOUNCE_MS = "debounce_interval_ms";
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
        }

        @Override
        public void draw(Canvas canvas) {
            int w = getBounds().width();
            int h = getBounds().height();
            if (w <= 0 || h <= 0) return;

            int topColor = isDark ? Color.parseColor("#0D131A") : Color.parseColor("#EEF4FA");
            int midColor = isDark ? Color.parseColor("#131C26") : Color.parseColor("#F5F8FC");
            int botColor = isDark ? Color.parseColor("#0A0F14") : Color.parseColor("#E6EFF8");

            bgPaint.setShader(new LinearGradient(
                    0, 0, w, h,
                    new int[]{topColor, midColor, botColor},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, bgPaint);

            float maxDim = (float) Math.hypot(w, h);
            float step = maxDim / 9f;
            wavePaint.setStrokeWidth(Math.max(2f, w * 0.0045f));

            // Нижний центр NFC-волн
            float cx1 = w * 0.85f;
            float cy1 = h * 0.88f;
            for (int i = 1; i <= 10; i++) {
                float radius = step * i;
                int alpha = Math.max(8, (isDark ? 34 : 38) - i * 3);
                wavePaint.setColor(isDark
                        ? Color.argb(alpha, 100, 181, 246)
                        : Color.argb(alpha, 25, 118, 210));
                canvas.drawCircle(cx1, cy1, radius, wavePaint);
            }

            // Верхний центр NFC-волн для равномерного покрытия всей площади
            float cx2 = w * 0.15f;
            float cy2 = h * 0.12f;
            for (int i = 1; i <= 9; i++) {
                float radius = step * i;
                int alpha = Math.max(6, (isDark ? 28 : 32) - i * 3);
                wavePaint.setColor(isDark
                        ? Color.argb(alpha, 77, 182, 172)
                        : Color.argb(alpha, 0, 137, 123));
                canvas.drawCircle(cx2, cy2, radius, wavePaint);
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
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (!isDark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);

        String savedLang = prefs.getString(KEY_APP_LANG, "auto");
        boolean isRu = "ru".equals(savedLang)
                || ("auto".equals(savedLang) && "ru".equalsIgnoreCase(Locale.getDefault().getLanguage()));

        int primaryText = isDark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
        int secondaryText = isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
        int cardBgColor = isDark ? Color.parseColor("#CC1B2430") : Color.parseColor("#E6FFFFFF");
        int dividerColor = isDark ? Color.parseColor("#2694A3B8") : Color.parseColor("#1F0F172A");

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
        titleView.setPadding(dp(4), 0, dp(4), dp(6));
        root.addView(titleView);

        if (!isXposedActive) {
            TextView statusView = new TextView(this);
            statusView.setText(isRu
                    ? "Модуль не активен! Включите его в LSPosed и перезагрузите устройство."
                    : "Module is not active! Enable it in LSPosed and reboot.");
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            statusView.setTextColor(isDark ? Color.parseColor("#FCA5A5") : Color.parseColor("#B91C1C"));
            statusView.setPadding(dp(4), dp(2), dp(4), dp(12));
            root.addView(statusView);
        } else {
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)));
            root.addView(spacer);
        }

        // Карточка 1: Язык и основные параметры
        LinearLayout mainCard = createCard(cardBgColor, isDark);
        root.addView(mainCard);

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
        langPill.setPadding(dp(14), dp(6), dp(14), dp(6));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.parseColor("#1976D2"));
        pillBg.setCornerRadius(dp(16));
        langPill.setBackground(pillBg);
        langRow.addView(langPill);

        langRow.setOnClickListener(v -> showLanguageDialog(isRu));
        mainCard.addView(langRow);

        addDivider(mainCard, dividerColor);

        addSwitchRow(mainCard, primaryText, secondaryText,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> {
                    prefs.edit().putBoolean(KEY_ENABLED, checked).apply();
                    showRebootDialog(isRu, isRu
                            ? "Состояние модуля изменено. Рекомендуется перезагрузить устройство, чтобы изменения гарантированно вступили в силу."
                            : "Module state changed. A reboot is recommended to ensure the changes take full effect.");
                });

        addDivider(mainCard, dividerColor);

        addSwitchRow(mainCard, primaryText, secondaryText,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(mainCard, dividerColor);

        addSwitchRow(mainCard, primaryText, secondaryText,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        // Карточка 2: NFC
        LinearLayout nfcCard = createCard(cardBgColor, isDark);
        root.addView(nfcCard);

        addSwitchRow(nfcCard, primaryText, secondaryText,
                isRu ? "Автоматически включать NFC" : "Auto-enable NFC",
                isRu ? "Включать NFC при двойном нажатии кнопки питания, если он выключен" : "Turn on NFC on double power press if currently disabled",
                prefs.getBoolean(KEY_AUTO_NFC, false),
                checked -> saveBool(KEY_AUTO_NFC, checked, isRu));

        addDivider(nfcCard, dividerColor);

        LinearLayout nfcTimerRow = new LinearLayout(this);
        nfcTimerRow.setOrientation(LinearLayout.HORIZONTAL);
        nfcTimerRow.setGravity(Gravity.CENTER_VERTICAL);
        nfcTimerRow.setPadding(0, dp(6), 0, dp(4));

        LinearLayout nfcTimerCol = new LinearLayout(this);
        nfcTimerCol.setOrientation(LinearLayout.VERTICAL);
        nfcTimerCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView nfcTimerTitle = new TextView(this);
        nfcTimerTitle.setText(isRu ? "Автовыключение NFC" : "Auto-disable NFC timer");
        nfcTimerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        nfcTimerTitle.setTypeface(null, Typeface.BOLD);
        nfcTimerTitle.setTextColor(primaryText);
        nfcTimerCol.addView(nfcTimerTitle);

        TextView nfcTimerDesc = new TextView(this);
        nfcTimerDesc.setText(isRu ? "Выключить NFC обратно, если его включил модуль" : "Turn NFC off after timeout if enabled by module");
        nfcTimerDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        nfcTimerDesc.setTextColor(secondaryText);
        nfcTimerCol.addView(nfcTimerDesc);

        TextView nfcTimerVal = new TextView(this);
        int curTimeout = prefs.getInt(KEY_NFC_TIMEOUT, 120);
        nfcTimerVal.setText(formatTimeoutLabel(curTimeout, isRu));
        nfcTimerVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        nfcTimerVal.setTypeface(null, Typeface.BOLD);
        nfcTimerVal.setTextColor(Color.parseColor("#1976D2"));
        nfcTimerVal.setPadding(dp(10), dp(6), dp(4), dp(6));

        nfcTimerRow.addView(nfcTimerCol);
        nfcTimerRow.addView(nfcTimerVal);
        nfcTimerRow.setOnClickListener(v -> showNfcTimeoutDialog(nfcTimerVal, isRu));
        nfcCard.addView(nfcTimerRow);

        // Карточка 3: Умная защита от ложных нажатий
        LinearLayout guardCard = createCard(cardBgColor, isDark);
        root.addView(guardCard);

        addSwitchRow(guardCard, primaryText, secondaryText,
                isRu ? "Защита от нажатий в кармане" : "Pocket protection",
                isRu ? "Не срабатывать при выключенном экране, если закрыт датчик приближения" : "Block trigger when screen is off and proximity sensor is covered",
                prefs.getBoolean(KEY_POCKET_MODE, true),
                checked -> saveBool(KEY_POCKET_MODE, checked, isRu));

        addDivider(guardCard, dividerColor);

        addSwitchRow(guardCard, primaryText, secondaryText,
                isRu ? "Не перехватывать во время звонка" : "Ignore during phone calls",
                isRu ? "Отключать запуск кошелька при активном голосовом вызове" : "Disable wallet launch while in an active call",
                prefs.getBoolean(KEY_IGNORE_CALL, true),
                checked -> saveBool(KEY_IGNORE_CALL, checked, isRu));

        addDivider(guardCard, dividerColor);

        addSwitchRow(guardCard, primaryText, secondaryText,
                isRu ? "Не перехватывать, если открыта Камера" : "Ignore when Camera is open",
                isRu ? "Оставлять стандартное поведение кнопки при активной камере" : "Keep default button behavior while Camera app is in foreground",
                prefs.getBoolean(KEY_IGNORE_CAMERA, true),
                checked -> saveBool(KEY_IGNORE_CAMERA, checked, isRu));

        addDivider(guardCard, dividerColor);

        LinearLayout debounceRow = new LinearLayout(this);
        debounceRow.setOrientation(LinearLayout.HORIZONTAL);
        debounceRow.setGravity(Gravity.CENTER_VERTICAL);
        debounceRow.setPadding(0, dp(6), 0, dp(4));

        LinearLayout debounceCol = new LinearLayout(this);
        debounceCol.setOrientation(LinearLayout.VERTICAL);
        debounceCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView debounceTitle = new TextView(this);
        debounceTitle.setText(isRu ? "Защита от повторного срабатывания" : "Trigger cooldown interval");
        debounceTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        debounceTitle.setTypeface(null, Typeface.BOLD);
        debounceTitle.setTextColor(primaryText);
        debounceCol.addView(debounceTitle);

        TextView debounceDesc = new TextView(this);
        debounceDesc.setText(isRu ? "Минимальная пауза между запусками (мс)" : "Minimum delay between triggers (ms)");
        debounceDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        debounceDesc.setTextColor(secondaryText);
        debounceCol.addView(debounceDesc);

        TextView debounceVal = new TextView(this);
        int curDebounce = prefs.getInt(KEY_DEBOUNCE_MS, 800);
        debounceVal.setText(curDebounce + (isRu ? " мс" : " ms"));
        debounceVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        debounceVal.setTypeface(null, Typeface.BOLD);
        debounceVal.setTextColor(Color.parseColor("#1976D2"));
        debounceVal.setPadding(dp(10), dp(6), dp(4), dp(6));

        debounceRow.addView(debounceCol);
        debounceRow.addView(debounceVal);
        debounceRow.setOnClickListener(v -> showDebounceDialog(debounceVal, isRu));
        guardCard.addView(debounceRow);

        // Карточка 4: Activity оплаты / кошелёк
        LinearLayout payCard = createCard(cardBgColor, isDark);
        root.addView(payCard);

        TextView appTitle = new TextView(this);
        appTitle.setText(isRu ? "Activity оплаты / кошелёк" : "Payment activity / wallet");
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setTextColor(primaryText);
        appTitle.setPadding(0, dp(2), 0, dp(4));
        payCard.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentAppView.setTextColor(secondaryText);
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
            showRebootDialog(isRu, isRu
                    ? "Выбран Google Кошелёк. Перезагрузите устройство, чтобы изменения гарантированно вступили в силу."
                    : "Google Wallet selected. Please reboot your device to ensure the changes take effect.");
        });
        btnRow.addView(resetBtn);

        payCard.addView(btnRow);
        setContentView(scrollView);
    }

    private LinearLayout createCard(int bgColor, boolean isDark) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        card.setPadding(p, dp(12), p, dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(params);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(bgColor);
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(1), isDark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#18000000"));
        card.setBackground(shape);
        return card;
    }

    private void showRebootDialog(boolean isRu, String message) {
        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Требуется перезагрузка" : "Reboot required")
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String formatTimeoutLabel(int sec, boolean isRu) {
        if (sec <= 0) return isRu ? "Выкл" : "Off";
        int min = sec / 60;
        return min + (isRu ? " мин" : " min");
    }

    private void showNfcTimeoutDialog(TextView targetView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"Не выключать", "1 минута", "2 минуты", "5 минут"}
                : new String[]{"Do not disable", "1 minute", "2 minutes", "5 minutes"};
        int[] values = {0, 60, 120, 300};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Автовыключение NFC" : "Auto-disable NFC")
                .setItems(labels, (d, which) -> {
                    int val = values[which];
                    prefs.edit().putInt(KEY_NFC_TIMEOUT, val).apply();
                    targetView.setText(formatTimeoutLabel(val, isRu));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showDebounceDialog(TextView targetView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"400 мс (быстро)", "600 мс", "800 мс (по умолчанию)", "1000 мс"}
                : new String[]{"400 ms (fast)", "600 ms", "800 ms (default)", "1000 ms"};
        int[] values = {400, 600, 800, 1000};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Защита от повторного срабатывания" : "Trigger cooldown")
                .setItems(labels, (d, which) -> {
                    int val = values[which];
                    prefs.edit().putInt(KEY_DEBOUNCE_MS, val).apply();
                    targetView.setText(val + (isRu ? " мс" : " ms"));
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
                "com.revolut.revolut"
        ));

        Set<String> candidatePkgs = new HashSet<>(nfcPackages);
        candidatePkgs.addAll(knownPayPkgs);

        for (String pkg : candidatePkgs) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                String appName = pm.getApplicationLabel(ai).toString();
                Drawable icon = pm.getApplicationIcon(ai);
                Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
                if (launchIntent != null && launchIntent.getComponent() != null) {
                    String actName = launchIntent.getComponent().getClassName();
                    String target = pkg + "/" + actName;
                    if (!seenTargets.contains(target)) {
                        seenTargets.add(target);
                        String tag = nfcPackages.contains(pkg) ? " [NFC Pay]" : "";
                        result.add(new PayActivityEntry(appName + tag, target, icon));
                    }
                }
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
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
        List<PayActivityEntry> itemsList = loadPaymentActivities(isRu);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(4));

        if (itemsList.isEmpty()) {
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
                LinearLayout.LayoutParams.MATCH_PARENT, dp(320));
        listView.setLayoutParams(listParams);
        container.addView(listView);

        ArrayAdapter<PayActivityEntry> adapter = new ArrayAdapter<PayActivityEntry>(this, 0, itemsList) {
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
                    targetTv.setText(entry.target);
                }
                return row;
            }
        };
        listView.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isRu ? "Выберите Activity оплаты" : "Choose payment Activity")
                .setView(container)
                .setNeutralButton(isRu ? "Ввести вручную" : "Enter manually", (d, w) -> showManualTargetDialog(currentAppView, isRu))
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            PayActivityEntry selected = itemsList.get(position);
            prefs.edit().putString(KEY_TARGET_PKG, selected.target).apply();
            updateTargetLabel(currentAppView, selected.target);
            dialog.dismiss();
            showRebootDialog(isRu, isRu
                    ? "Activity оплаты изменена. Перезагрузите устройство, чтобы изменения гарантированно вступили в силу."
                    : "Payment Activity changed. Please reboot your device to ensure the changes take effect.");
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
                        showRebootDialog(isRu, isRu
                                ? "Целевая Activity сохранена. Перезагрузите устройство, чтобы изменения гарантированно вступили в силу."
                                : "Target Activity saved. Please reboot your device to ensure the changes take effect.");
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
