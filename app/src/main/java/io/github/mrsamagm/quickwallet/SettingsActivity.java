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
    public static final String KEY_TARGET_PKG = "target_package";
    public static final String KEY_APP_LANG = "app_language";

    public static final String KEY_AUTO_NFC = "auto_nfc_enabled";
    public static final String KEY_NFC_TIMEOUT = "nfc_off_timeout_sec";
    public static final String KEY_POCKET_MODE = "pocket_mode_enabled";
    public static final String KEY_IGNORE_CALL = "ignore_in_call";
    public static final String KEY_IGNORE_CAMERA = "ignore_in_camera";
    public static final String KEY_DEBOUNCE_MS = "debounce_delay_ms";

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

            int topColor = isDark ? Color.parseColor("#0D1520") : Color.parseColor("#EEF5FF");
            int bottomColor = isDark ? Color.parseColor("#131B26") : Color.parseColor("#F8FAFD");
            bgPaint.setShader(new LinearGradient(0, 0, w, h, topColor, bottomColor, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, bgPaint);

            wavePaint.setColor(isDark ? Color.parseColor("#1842A5F5") : Color.parseColor("#181976D2"));
            float cx = w * 0.88f;
            float cy = h * 0.14f;
            for (int i = 1; i <= 4; i++) {
                wavePaint.setStrokeWidth(i * 2.5f);
                canvas.drawCircle(cx, cy, w * 0.16f * i, wavePaint);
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

        String savedLang = prefs.getString(KEY_APP_LANG, "auto");
        boolean isRu = "ru".equals(savedLang)
                || ("auto".equals(savedLang) && "ru".equalsIgnoreCase(Locale.getDefault().getLanguage()));

        int nightMask = getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = (nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES);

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
        root.addView(titleView);

        if (!isXposedActive) {
            TextView statusView = new TextView(this);
            statusView.setText(isRu
                    ? "Модуль не активен! Включите Quick Pay в LSPosed и перезагрузите устройство."
                    : "Module is not active! Enable Quick Pay in LSPosed and reboot.");
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            statusView.setTextColor(Color.parseColor("#C62828"));
            statusView.setPadding(0, dp(8), 0, dp(12));
            root.addView(statusView);
        } else {
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)));
            root.addView(spacer);
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(16));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(isDark ? Color.parseColor("#CC1B2432") : Color.parseColor("#E6FFFFFF"));
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1), isDark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#18000000"));
        card.setBackground(cardBg);
        root.addView(card);

        // Язык
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(6), 0, dp(8));

        TextView langLabel = new TextView(this);
        langLabel.setText("Language / Язык");
        langLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        langLabel.setTypeface(null, Typeface.BOLD);
        langLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        langRow.addView(langLabel);

        TextView langPill = new TextView(this);
        String langDisplay = "auto".equals(savedLang) ? "Auto" : ("ru".equals(savedLang) ? "Русский" : "English");
        langPill.setText(langDisplay);
        langPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        langPill.setTypeface(null, Typeface.BOLD);
        langPill.setTextColor(Color.WHITE);
        langPill.setPadding(dp(16), dp(8), dp(16), dp(8));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.parseColor("#1976D2"));
        pillBg.setCornerRadius(dp(18));
        langPill.setBackground(pillBg);
        langRow.addView(langPill);

        langRow.setOnClickListener(v -> showLanguageDialog(isRu));
        card.addView(langRow);

        addDivider(card);

        // 1. Включить модуль
        addSwitchRow(card,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> saveBool(KEY_ENABLED, checked, isRu));

        addDivider(card);

        // 2. Заблокированный экран
        addSwitchRow(card,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(card);

        // 3. Виброотклик
        addSwitchRow(card,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        addDivider(card);

        // 4. Авто-включение NFC
        addSwitchRow(card,
                isRu ? "Автоматически включать NFC" : "Auto-enable NFC",
                isRu ? "Включать NFC при запуске оплаты, если он был выключен" : "Turn on NFC when payment is triggered if it was off",
                prefs.getBoolean(KEY_AUTO_NFC, false),
                checked -> saveBool(KEY_AUTO_NFC, checked, isRu));

        addDivider(card);

        // 5. Таймер автовыключения NFC
        LinearLayout nfcTimeoutRow = new LinearLayout(this);
        nfcTimeoutRow.setOrientation(LinearLayout.HORIZONTAL);
        nfcTimeoutRow.setGravity(Gravity.CENTER_VERTICAL);
        nfcTimeoutRow.setPadding(0, dp(8), 0, dp(8));

        LinearLayout nfcTextCol = new LinearLayout(this);
        nfcTextCol.setOrientation(LinearLayout.VERTICAL);
        nfcTextCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView nfcTitle = new TextView(this);
        nfcTitle.setText(isRu ? "Автовыключение NFC" : "Auto-disable NFC");
        nfcTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        nfcTitle.setTypeface(null, Typeface.BOLD);
        nfcTextCol.addView(nfcTitle);

        TextView nfcDesc = new TextView(this);
        nfcDesc.setText(isRu ? "Выключить NFC обратно, если модуль включил его сам" : "Turn NFC back off if it was enabled by the module");
        nfcDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        nfcDesc.setAlpha(0.75f);
        nfcTextCol.addView(nfcDesc);
        nfcTimeoutRow.addView(nfcTextCol);

        TextView nfcValView = new TextView(this);
        int curNfcTimeout = prefs.getInt(KEY_NFC_TIMEOUT, 120);
        nfcValView.setText(formatTimeoutLabel(curNfcTimeout, isRu));
        nfcValView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        nfcValView.setTypeface(null, Typeface.BOLD);
        nfcValView.setTextColor(Color.parseColor("#1976D2"));
        nfcValView.setPadding(dp(8), dp(4), 0, dp(4));
        nfcTimeoutRow.addView(nfcValView);

        nfcTimeoutRow.setOnClickListener(v -> showNfcTimeoutDialog(nfcValView, isRu));
        card.addView(nfcTimeoutRow);

        addDivider(card);

        // 6. Защита в кармане
        addSwitchRow(card,
                isRu ? "Блокировка в кармане" : "Pocket protection",
                isRu ? "Проверять датчик приближения при выключенном экране" : "Check proximity sensor when screen is off",
                prefs.getBoolean(KEY_POCKET_MODE, true),
                checked -> saveBool(KEY_POCKET_MODE, checked, isRu));

        addDivider(card);

        // 7. Игнорировать во время звонка
        addSwitchRow(card,
                isRu ? "Не срабатывать во время звонка" : "Ignore during phone call",
                isRu ? "Пропускать нажатие при активном голосовом вызове" : "Skip trigger when a call is active",
                prefs.getBoolean(KEY_IGNORE_CALL, true),
                checked -> saveBool(KEY_IGNORE_CALL, checked, isRu));

        addDivider(card);

        // 8. Игнорировать в камере
        addSwitchRow(card,
                isRu ? "Не срабатывать в камере" : "Ignore in Camera app",
                isRu ? "Оставить стандартное поведение, когда открыта камера" : "Keep default behavior when Camera is open",
                prefs.getBoolean(KEY_IGNORE_CAMERA, true),
                checked -> saveBool(KEY_IGNORE_CAMERA, checked, isRu));

        addDivider(card);

        // 9. Задержка / антидребезг срабатывания
        LinearLayout delayRow = new LinearLayout(this);
        delayRow.setOrientation(LinearLayout.HORIZONTAL);
        delayRow.setGravity(Gravity.CENTER_VERTICAL);
        delayRow.setPadding(0, dp(8), 0, dp(8));

        LinearLayout delayTextCol = new LinearLayout(this);
        delayTextCol.setOrientation(LinearLayout.VERTICAL);
        delayTextCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView delayTitle = new TextView(this);
        delayTitle.setText(isRu ? "Защита от повторного нажатия" : "Anti-bounce cooldown");
        delayTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        delayTitle.setTypeface(null, Typeface.BOLD);
        delayTextCol.addView(delayTitle);

        TextView delayDesc = new TextView(this);
        delayDesc.setText(isRu ? "Минимальный интервал между срабатываниями" : "Minimum cooldown between triggers");
        delayDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        delayDesc.setAlpha(0.75f);
        delayTextCol.addView(delayDesc);
        delayRow.addView(delayTextCol);

        TextView delayValView = new TextView(this);
        int curDelay = prefs.getInt(KEY_DEBOUNCE_MS, 800);
        delayValView.setText(curDelay + (isRu ? " мс" : " ms"));
        delayValView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        delayValView.setTypeface(null, Typeface.BOLD);
        delayValView.setTextColor(Color.parseColor("#1976D2"));
        delayValView.setPadding(dp(8), dp(4), 0, dp(4));
        delayRow.addView(delayValView);

        delayRow.setOnClickListener(v -> showDebounceDialog(delayValView, isRu));
        card.addView(delayRow);

        addDivider(card);

        // 10. Выбор Activity оплаты
        TextView appTitle = new TextView(this);
        appTitle.setText(isRu ? "Activity оплаты / кошелёк" : "Payment activity / wallet");
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setPadding(0, dp(8), 0, dp(4));
        card.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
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
            Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(resetBtn);

        card.addView(btnRow);
        setContentView(scrollView);
    }

    private String formatTimeoutLabel(int sec, boolean isRu) {
        if (sec <= 0) return isRu ? "Выкл" : "Off";
        int min = sec / 60;
        return min + (isRu ? " мин" : " min");
    }

    private void showNfcTimeoutDialog(TextView targetView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"Не выключать", "1 минута", "2 минуты", "5 минут"}
                : new String[]{"Do not turn off", "1 minute", "2 minutes", "5 minutes"};
        int[] values = {0, 60, 120, 300};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Автовыключение NFC" : "Auto-disable NFC")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_NFC_TIMEOUT, values[which]).apply();
                    targetView.setText(formatTimeoutLabel(values[which], isRu));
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
                .setTitle(isRu ? "Интервал защиты от повторов" : "Anti-bounce cooldown")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_DEBOUNCE_MS, values[which]).apply();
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
            Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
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
                        Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface OnToggleListener {
        void onToggle(boolean checked);
    }

    private void addSwitchRow(LinearLayout parent, String title, String desc, boolean initial, OnToggleListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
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
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvDesc.setAlpha(0.75f);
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

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.setMargins(0, dp(6), 0, dp(6));
        divider.setLayoutParams(params);
        divider.setBackgroundColor(Color.parseColor("#22888888"));
        parent.addView(divider);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
