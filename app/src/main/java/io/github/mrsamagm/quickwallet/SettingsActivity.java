package io.github.mrsamagm.quickwallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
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
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SettingsActivity extends Activity {

    public static final String PREFS_NAME = PrefsContract.PREFS_NAME;
    public static final String KEY_ENABLED = PrefsContract.KEY_ENABLED;
    public static final String KEY_ALLOW_LOCKED = PrefsContract.KEY_ALLOW_LOCKED;
    public static final String KEY_VIBRATE = PrefsContract.KEY_VIBRATE;
    public static final String KEY_TARGET_PKG = PrefsContract.KEY_TARGET_PKG;
    public static final String KEY_APP_LANG = PrefsContract.KEY_APP_LANG;

    public static final String KEY_AUTO_NFC = PrefsContract.KEY_AUTO_NFC;
    public static final String KEY_NFC_TIMEOUT = PrefsContract.KEY_NFC_TIMEOUT;
    public static final String KEY_POCKET_MODE = PrefsContract.KEY_POCKET_MODE;
    public static final String KEY_IGNORE_CALL = PrefsContract.KEY_IGNORE_CALL;
    public static final String KEY_IGNORE_CAMERA = PrefsContract.KEY_IGNORE_CAMERA;
    public static final String KEY_COOLDOWN_MS = PrefsContract.KEY_COOLDOWN_MS;
    public static final String KEY_DEBOUNCE_MS = PrefsContract.KEY_COOLDOWN_MS;

    public static final String DEFAULT_WALLET_PKG = PrefsContract.DEFAULT_WALLET_PKG;
    public static final String DEFAULT_WALLET_TARGET = PrefsContract.DEFAULT_WALLET_TARGET;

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
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PayWaveBackgroundDrawable(boolean isDark) {
            this.isDark = isDark;
            wavePaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;

            int cTop = isDark ? Color.parseColor("#0B1018") : Color.parseColor("#EAF2FF");
            int cMid = isDark ? Color.parseColor("#111A27") : Color.parseColor("#F5F9FF");
            int cBot = isDark ? Color.parseColor("#142234") : Color.parseColor("#DCEBFF");
            bgPaint.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                    new int[]{cTop, cMid, cBot}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, bgPaint);

            glowPaint.setColor(isDark ? Color.argb(32, 33, 150, 243) : Color.argb(45, 25, 118, 210));
            canvas.drawCircle(w * 0.85f, h * 0.14f, w * 0.48f, glowPaint);
            canvas.drawCircle(w * 0.15f, h * 0.88f, w * 0.55f, glowPaint);

            float maxR = (float) Math.hypot(w, h);
            float step = w * 0.11f;
            wavePaint.setStrokeWidth(w * 0.005f);

            float cx1 = w * 0.90f;
            float cy1 = h * 0.12f;
            for (float r = step; r < maxR; r += step) {
                int alpha = isDark ? 24 : 28;
                wavePaint.setColor(isDark ? Color.argb(alpha, 100, 181, 246) : Color.argb(alpha, 25, 118, 210));
                canvas.drawCircle(cx1, cy1, r, wavePaint);
            }

            float cx2 = w * 0.10f;
            float cy2 = h * 0.88f;
            for (float r = step * 1.2f; r < maxR; r += step * 1.2f) {
                int alpha = isDark ? 20 : 24;
                wavePaint.setColor(isDark ? Color.argb(alpha, 66, 165, 245) : Color.argb(alpha, 30, 136, 229));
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

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        final boolean isDark = (nightModeFlags == Configuration.UI_MODE_NIGHT_YES);

        int textPrimary = isDark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
        int textSecondary = isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
        int cardBgColor = isDark ? Color.parseColor("#CC182232") : Color.parseColor("#E6FFFFFF");
        int cardStrokeColor = isDark ? Color.parseColor("#3364B5F6") : Color.parseColor("#261976D2");
        int dividerColor = isDark ? Color.parseColor("#2294A3B8") : Color.parseColor("#1A0F172A");

        String savedLang = prefs.getString(KEY_APP_LANG, "auto");
        final boolean isRu = "ru".equals(savedLang)
                || ("auto".equals(savedLang) && "ru".equalsIgnoreCase(Locale.getDefault().getLanguage()));

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setFitsSystemWindows(true);
        scrollView.setBackground(new PayWaveBackgroundDrawable(isDark));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        int pad = dp(18);
        root.setPadding(pad, dp(42), pad, dp(110));
        scrollView.addView(root);

        TextView titleView = new TextView(this);
        titleView.setText(isRu ? "Настройки" : "Settings");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(textPrimary);
        root.addView(titleView);

        // Живая карточка статуса хуков из system_server
        LinearLayout cardStatus = createCard(cardBgColor, cardStrokeColor);
        LinearLayout.LayoutParams statusLp = (LinearLayout.LayoutParams) cardStatus.getLayoutParams();
        statusLp.topMargin = dp(12);
        cardStatus.setLayoutParams(statusLp);
        root.addView(cardStatus);

        TextView statusTitleView = new TextView(this);
        statusTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        statusTitleView.setTypeface(null, Typeface.BOLD);
        cardStatus.addView(statusTitleView);

        TextView statusDetailsView = new TextView(this);
        statusDetailsView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statusDetailsView.setTextColor(textSecondary);
        statusDetailsView.setPadding(0, dp(4), 0, 0);
        cardStatus.addView(statusDetailsView);

        if (!isXposedActive) {
            statusTitleView.setText(isRu ? "● Модуль не активен в LSPosed" : "● Module inactive in LSPosed");
            statusTitleView.setTextColor(Color.parseColor("#EF4444"));
            statusDetailsView.setText(isRu
                    ? "Включите Quick Pay в LSPosed (область: System Framework) и перезагрузите устройство."
                    : "Enable Quick Pay in LSPosed (scope: System Framework) and reboot your device.");
        } else {
            statusTitleView.setText(isRu ? "● Проверка хуков system_server..." : "● Checking system_server hooks...");
            statusTitleView.setTextColor(Color.parseColor("#F59E0B"));
            statusDetailsView.setText(isRu
                    ? "Отправка пинга в системный процесс..."
                    : "Pinging system framework process...");
            pingSystemHooks(statusTitleView, statusDetailsView, isRu);
        }

        // Карточка 1: Язык и основные переключатели
        LinearLayout cardMain = createCard(cardBgColor, cardStrokeColor);
        root.addView(cardMain);

        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(4), 0, dp(6));

        TextView langLabel = new TextView(this);
        langLabel.setText("Language / Язык");
        langLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        langLabel.setTypeface(null, Typeface.BOLD);
        langLabel.setTextColor(textPrimary);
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
        cardMain.addView(langRow);

        addDivider(cardMain, dividerColor);

        addSwitchRow(cardMain, textPrimary, textSecondary,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> {
                    saveBool(KEY_ENABLED, checked, isRu);
                    showRebootNoticeDialog(isRu);
                });

        addDivider(cardMain, dividerColor);

        addSwitchRow(cardMain, textPrimary, textSecondary,
                isRu ? "Подавлять системную Камеру HyperOS" : "Suppress HyperOS system Camera",
                isRu ? "Блокировать параллельный запуск камеры по 2x нажатию питания" : "Prevent system camera from opening alongside wallet on double-press",
                prefs.getBoolean(PrefsContract.KEY_SUPPRESS_CAMERA, true),
                checked -> saveBool(PrefsContract.KEY_SUPPRESS_CAMERA, checked, isRu));

        addDivider(cardMain, dividerColor);

        addSwitchRow(cardMain, textPrimary, textSecondary,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(cardMain, dividerColor);

        addSwitchRow(cardMain, textPrimary, textSecondary,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        // Карточка 2: NFC, авто-яркость QR-кодов и защита
        LinearLayout cardSmart = createCard(cardBgColor, cardStrokeColor);
        root.addView(cardSmart);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Автоматически включать NFC" : "Auto-enable NFC",
                isRu ? "Включать NFC при двойном нажатии, если он выключен" : "Enable NFC on double-press if currently turned off",
                prefs.getBoolean(KEY_AUTO_NFC, false),
                checked -> saveBool(KEY_AUTO_NFC, checked, isRu));

        addDivider(cardSmart, dividerColor);

        LinearLayout nfcTimeoutRow = new LinearLayout(this);
        nfcTimeoutRow.setOrientation(LinearLayout.HORIZONTAL);
        nfcTimeoutRow.setGravity(Gravity.CENTER_VERTICAL);
        nfcTimeoutRow.setPadding(0, dp(6), 0, dp(6));

        TextView nfcTimeoutLabel = new TextView(this);
        nfcTimeoutLabel.setText(isRu ? "Автовыключение NFC" : "Auto-disable NFC");
        nfcTimeoutLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        nfcTimeoutLabel.setTypeface(null, Typeface.BOLD);
        nfcTimeoutLabel.setTextColor(textPrimary);
        nfcTimeoutLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nfcTimeoutRow.addView(nfcTimeoutLabel);

        TextView nfcTimeoutVal = new TextView(this);
        nfcTimeoutVal.setText(formatNfcTimeout(prefs.getInt(KEY_NFC_TIMEOUT, 120), isRu));
        nfcTimeoutVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        nfcTimeoutVal.setTypeface(null, Typeface.BOLD);
        nfcTimeoutVal.setTextColor(Color.parseColor("#1976D2"));
        nfcTimeoutRow.addView(nfcTimeoutVal);

        nfcTimeoutRow.setOnClickListener(v -> showNfcTimeoutDialog(nfcTimeoutVal, isRu));
        cardSmart.addView(nfcTimeoutRow);

        addDivider(cardSmart, dividerColor);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Макс. яркость для QR-кодов" : "Max brightness for QR codes",
                isRu ? "Временно ставить 100% яркость и таймаут 60 сек при запуске" : "Temporarily boost screen brightness to 100% & 60s timeout on launch",
                prefs.getBoolean(PrefsContract.KEY_BOOST_BRIGHTNESS, false),
                checked -> saveBool(PrefsContract.KEY_BOOST_BRIGHTNESS, checked, isRu));

        addDivider(cardSmart, dividerColor);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Авто-яркость только на разблокированном экране" : "Boost brightness only when unlocked",
                isRu ? "Не слепить экран при разблокировке из кармана" : "Avoid blinding screen when waking from locked state",
                prefs.getBoolean(PrefsContract.KEY_BRIGHTNESS_ONLY_UNLOCKED, true),
                checked -> saveBool(PrefsContract.KEY_BRIGHTNESS_ONLY_UNLOCKED, checked, isRu));

        addDivider(cardSmart, dividerColor);

        LinearLayout brightDurRow = new LinearLayout(this);
        brightDurRow.setOrientation(LinearLayout.HORIZONTAL);
        brightDurRow.setGravity(Gravity.CENTER_VERTICAL);
        brightDurRow.setPadding(0, dp(6), 0, dp(6));

        TextView brightDurLabel = new TextView(this);
        brightDurLabel.setText(isRu ? "Длительность авто-яркости" : "Brightness boost duration");
        brightDurLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        brightDurLabel.setTypeface(null, Typeface.BOLD);
        brightDurLabel.setTextColor(textPrimary);
        brightDurLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        brightDurRow.addView(brightDurLabel);

        TextView brightDurVal = new TextView(this);
        brightDurVal.setText(prefs.getInt(PrefsContract.KEY_BRIGHTNESS_DURATION_SEC, 20) + (isRu ? " сек" : " sec"));
        brightDurVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        brightDurVal.setTypeface(null, Typeface.BOLD);
        brightDurVal.setTextColor(Color.parseColor("#1976D2"));
        brightDurRow.addView(brightDurVal);

        brightDurRow.setOnClickListener(v -> showBrightnessDurationDialog(brightDurVal, isRu));
        cardSmart.addView(brightDurRow);

        addDivider(cardSmart, dividerColor);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Блокировка в кармане" : "Pocket mode protection",
                isRu ? "Проверять датчик приближения при выключенном экране" : "Check proximity sensor when screen is off",
                prefs.getBoolean(KEY_POCKET_MODE, true),
                checked -> saveBool(KEY_POCKET_MODE, checked, isRu));

        addDivider(cardSmart, dividerColor);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Не срабатывать во время звонка" : "Ignore during phone call",
                isRu ? "Отключать перехват во время голосового вызова" : "Disable shortcut while in a voice call",
                prefs.getBoolean(KEY_IGNORE_CALL, true),
                checked -> saveBool(KEY_IGNORE_CALL, checked, isRu));

        addDivider(cardSmart, dividerColor);

        addSwitchRow(cardSmart, textPrimary, textSecondary,
                isRu ? "Не срабатывать в камере" : "Ignore when camera is open",
                isRu ? "Пропускать двойное нажатие, если открыта камера" : "Skip shortcut when camera app is in foreground",
                prefs.getBoolean(KEY_IGNORE_CAMERA, true),
                checked -> saveBool(KEY_IGNORE_CAMERA, checked, isRu));

        addDivider(cardSmart, dividerColor);

        LinearLayout debounceRow = new LinearLayout(this);
        debounceRow.setOrientation(LinearLayout.HORIZONTAL);
        debounceRow.setGravity(Gravity.CENTER_VERTICAL);
        debounceRow.setPadding(0, dp(6), 0, dp(4));

        TextView debounceLabel = new TextView(this);
        debounceLabel.setText(isRu ? "Задержка антидребезга" : "Trigger cooldown");
        debounceLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        debounceLabel.setTypeface(null, Typeface.BOLD);
        debounceLabel.setTextColor(textPrimary);
        debounceLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        debounceRow.addView(debounceLabel);

        TextView debounceVal = new TextView(this);
        debounceVal.setText(prefs.getInt(KEY_COOLDOWN_MS, 800) + (isRu ? " мс" : " ms"));
        debounceVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        debounceVal.setTypeface(null, Typeface.BOLD);
        debounceVal.setTextColor(Color.parseColor("#1976D2"));
        debounceRow.addView(debounceVal);

        debounceRow.setOnClickListener(v -> showDebounceDialog(debounceVal, isRu));
        cardSmart.addView(debounceRow);

        // Карточка 3: Цель для ЗАБЛОКИРОВАННОГО экрана
        LinearLayout cardTargetLocked = createCard(cardBgColor, cardStrokeColor);
        root.addView(cardTargetLocked);

        TextView lockedTitle = new TextView(this);
        lockedTitle.setText(isRu ? "Цель: Заблокированный экран (NFC)" : "Target: Locked screen (NFC)");
        lockedTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        lockedTitle.setTypeface(null, Typeface.BOLD);
        lockedTitle.setTextColor(textPrimary);
        lockedTitle.setPadding(0, dp(2), 0, dp(6));
        cardTargetLocked.addView(lockedTitle);

        TextView currentLockedView = new TextView(this);
        currentLockedView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentLockedView.setTextColor(textSecondary);
        currentLockedView.setPadding(0, 0, 0, dp(12));
        updateTargetLabel(currentLockedView, prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET), false, isRu);
        cardTargetLocked.addView(currentLockedView);

        LinearLayout lockedBtnRow = new LinearLayout(this);
        lockedBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button selectLockedBtn = new Button(this);
        selectLockedBtn.setText(isRu ? "Выбрать" : "Select");
        selectLockedBtn.setOnClickListener(v -> showPaymentActivityPicker(currentLockedView, false, isRu));
        lockedBtnRow.addView(selectLockedBtn);

        Button testLockedBtn = new Button(this);
        testLockedBtn.setText(isRu ? "▶ Тест" : "▶ Test");
        LinearLayout.LayoutParams testLockedLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        testLockedLp.setMarginStart(dp(6));
        testLockedBtn.setLayoutParams(testLockedLp);
        testLockedBtn.setOnClickListener(v -> {
            String target = PrefsContract.resolveTarget(prefs, true);
            boolean boost = prefs.getBoolean(PrefsContract.KEY_BOOST_BRIGHTNESS, false)
                    && !prefs.getBoolean(PrefsContract.KEY_BRIGHTNESS_ONLY_UNLOCKED, true);
            triggerTestLaunch(target, boost, isRu);
        });
        lockedBtnRow.addView(testLockedBtn);

        Button resetLockedBtn = new Button(this);
        resetLockedBtn.setText("Wallet");
        LinearLayout.LayoutParams resetLockedLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resetLockedLp.setMarginStart(dp(6));
        resetLockedBtn.setLayoutParams(resetLockedLp);
        resetLockedBtn.setOnClickListener(v -> {
            prefs.edit().putString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET).apply();
            updateTargetLabel(currentLockedView, DEFAULT_WALLET_TARGET, false, isRu);
            Toast.makeText(this, isRu ? "Сброшено на Google Кошелёк" : "Reset to Google Wallet", Toast.LENGTH_SHORT).show();
        });
        lockedBtnRow.addView(resetLockedBtn);

        cardTargetLocked.addView(lockedBtnRow);

        // Карточка 4: Цель для РАЗБЛОКИРОВАННОГО экрана (например, QR-сканер)
        LinearLayout cardTargetUnlocked = createCard(cardBgColor, cardStrokeColor);
        root.addView(cardTargetUnlocked);

        TextView unlockedTitle = new TextView(this);
        unlockedTitle.setText(isRu ? "Цель: Разблокированный экран (QR / Банк)" : "Target: Unlocked screen (QR / Bank)");
        unlockedTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        unlockedTitle.setTypeface(null, Typeface.BOLD);
        unlockedTitle.setTextColor(textPrimary);
        unlockedTitle.setPadding(0, dp(2), 0, dp(6));
        cardTargetUnlocked.addView(unlockedTitle);

        TextView currentUnlockedView = new TextView(this);
        currentUnlockedView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentUnlockedView.setTextColor(textSecondary);
        currentUnlockedView.setPadding(0, 0, 0, dp(12));
        updateTargetLabel(currentUnlockedView,
                prefs.getString(PrefsContract.KEY_TARGET_UNLOCKED, PrefsContract.VALUE_SAME_AS_LOCKED),
                true, isRu);
        cardTargetUnlocked.addView(currentUnlockedView);

        LinearLayout unlockedBtnRow = new LinearLayout(this);
        unlockedBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button selectUnlockedBtn = new Button(this);
        selectUnlockedBtn.setText(isRu ? "Выбрать" : "Select");
        selectUnlockedBtn.setOnClickListener(v -> showPaymentActivityPicker(currentUnlockedView, true, isRu));
        unlockedBtnRow.addView(selectUnlockedBtn);

        Button testUnlockedBtn = new Button(this);
        testUnlockedBtn.setText(isRu ? "▶ Тест" : "▶ Test");
        LinearLayout.LayoutParams testUnlockedLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        testUnlockedLp.setMarginStart(dp(6));
        testUnlockedBtn.setLayoutParams(testUnlockedLp);
        testUnlockedBtn.setOnClickListener(v -> {
            String target = PrefsContract.resolveTarget(prefs, false);
            boolean boost = prefs.getBoolean(PrefsContract.KEY_BOOST_BRIGHTNESS, false);
            triggerTestLaunch(target, boost, isRu);
        });
        unlockedBtnRow.addView(testUnlockedBtn);

        Button sameAsLockedBtn = new Button(this);
        sameAsLockedBtn.setText(isRu ? "Как на блок." : "Same");
        LinearLayout.LayoutParams sameLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sameLp.setMarginStart(dp(6));
        sameAsLockedBtn.setLayoutParams(sameLp);
        sameAsLockedBtn.setOnClickListener(v -> {
            prefs.edit().putString(PrefsContract.KEY_TARGET_UNLOCKED, PrefsContract.VALUE_SAME_AS_LOCKED).apply();
            updateTargetLabel(currentUnlockedView, PrefsContract.VALUE_SAME_AS_LOCKED, true, isRu);
            Toast.makeText(this, isRu ? "Используется цель заблокированного экрана" : "Using locked screen target", Toast.LENGTH_SHORT).show();
        });
        unlockedBtnRow.addView(sameAsLockedBtn);

        cardTargetUnlocked.addView(unlockedBtnRow);

        setContentView(scrollView);
    }

    private void pingSystemHooks(final TextView titleView, final TextView detailsView, final boolean isRu) {
        final boolean[] responded = {false};
        Intent ping = new Intent(PrefsContract.ACTION_PING_HOOK);
        ping.setPackage("android");

        sendOrderedBroadcast(ping, null, new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                responded[0] = true;
                Bundle extras = getResultExtras(false);
                boolean active = extras != null && extras.getBoolean(PrefsContract.EXTRA_HOOK_ACTIVE, false);
                ArrayList<String> hooks = extras != null
                        ? extras.getStringArrayList(PrefsContract.EXTRA_ACTIVE_HOOKS) : null;

                if (active) {
                    titleView.setText(isRu ? "● Хуки system_server активны" : "● system_server hooks active");
                    titleView.setTextColor(Color.parseColor("#10B981"));
                    String hookList = (hooks != null && !hooks.isEmpty())
                            ? String.join(", ", hooks)
                            : "MainHook";
                    detailsView.setText((isRu ? "Зацепились: " : "Hooked: ") + hookList);
                } else {
                    titleView.setText(isRu ? "● Нет ответа от хука (нужна перезагрузка)" : "● No hook response (reboot needed)");
                    titleView.setTextColor(Color.parseColor("#F59E0B"));
                    detailsView.setText(isRu
                            ? "Перезагрузите устройство после обновления модуля в LSPosed."
                            : "Reboot your device after updating the module in LSPosed.");
                }
            }
        }, new Handler(Looper.getMainLooper()), Activity.RESULT_OK, null, null);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!responded[0]) {
                titleView.setText(isRu ? "● Ожидание перезагрузки" : "● Reboot required");
                titleView.setTextColor(Color.parseColor("#F59E0B"));
                detailsView.setText(isRu
                        ? "Модуль включён, но хуки v1.2 ещё не загружены в system_server."
                        : "Module enabled, but v1.2 hooks are not yet loaded into system_server.");
            }
        }, 1200L);
    }

    private void triggerTestLaunch(String target, boolean boostBrightness, boolean isRu) {
        if (target == null || target.isEmpty()) {
            target = DEFAULT_WALLET_TARGET;
        }

        // Отправляем команду в system_server (поддерживает и App Shortcuts, и авто-яркость)
        Intent testIntent = new Intent(PrefsContract.ACTION_TEST_LAUNCH);
        testIntent.setPackage("android");
        testIntent.putExtra(PrefsContract.EXTRA_TEST_TARGET, target);
        testIntent.putExtra(PrefsContract.EXTRA_TEST_BOOST, boostBrightness);
        sendBroadcast(testIntent);

        // Если это обычная Activity, пробуем также локальный запуск на случай, если телефон ещё не перезагружен
        if (!target.startsWith("shortcut:")) {
            try {
                String pkg = target;
                String act = null;
                int slash = target.indexOf('/');
                if (slash > 0) {
                    pkg = target.substring(0, slash).trim();
                    act = target.substring(slash + 1).trim();
                    if (act.startsWith(".")) act = pkg + act;
                }
                Intent local = new Intent();
                if (act != null && !act.isEmpty()) {
                    local.setClassName(pkg, act);
                } else {
                    local = getPackageManager().getLaunchIntentForPackage(pkg);
                }
                if (local != null) {
                    local.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(local);
                }
            } catch (Throwable ignored) {
            }
        }

        Toast.makeText(this, isRu ? "Тестовый запуск отправлен..." : "Test launch triggered...", Toast.LENGTH_SHORT).show();
    }

    private LinearLayout createCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(lp);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(18));
        gd.setStroke(dp(1), strokeColor);
        card.setBackground(gd);
        return card;
    }

    private void showRebootNoticeDialog(boolean isRu) {
        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Требуется перезагрузка" : "Reboot recommended")
                .setMessage(isRu
                        ? "Вы изменили ключевой параметр работы модуля. Чтобы изменения гарантированно вступили в силу в системном процессе, перезагрузите устройство."
                        : "You changed a core module setting. Please reboot your device to ensure the changes take effect in the system framework.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String formatNfcTimeout(int sec, boolean isRu) {
        if (sec <= 0) return isRu ? "Не выключать" : "Never";
        int min = sec / 60;
        return min + (isRu ? " мин" : " min");
    }

    private void showNfcTimeoutDialog(TextView valueView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"Не выключать", "1 мин", "2 мин", "5 мин"}
                : new String[]{"Never", "1 min", "2 min", "5 min"};
        int[] values = {0, 60, 120, 300};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Автовыключение NFC" : "Auto-disable NFC")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_NFC_TIMEOUT, values[which]).apply();
                    valueView.setText(formatNfcTimeout(values[which], isRu));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showBrightnessDurationDialog(TextView valueView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"15 сек", "20 сек (по умолчанию)", "30 сек", "45 сек"}
                : new String[]{"15 sec", "20 sec (default)", "30 sec", "45 sec"};
        int[] values = {15, 20, 30, 45};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Длительность авто-яркости" : "Brightness boost duration")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(PrefsContract.KEY_BRIGHTNESS_DURATION_SEC, values[which]).apply();
                    valueView.setText(values[which] + (isRu ? " сек" : " sec"));
                    Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showDebounceDialog(TextView valueView, boolean isRu) {
        String[] labels = isRu
                ? new String[]{"400 мс", "600 мс", "800 мс (по умолчанию)", "1000 мс"}
                : new String[]{"400 ms", "600 ms", "800 ms (default)", "1000 ms"};
        int[] values = {400, 600, 800, 1000};

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Задержка антидребезга" : "Trigger cooldown")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt(KEY_COOLDOWN_MS, values[which]).apply();
                    valueView.setText(values[which] + (isRu ? " мс" : " ms"));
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

    private void updateTargetLabel(TextView view, String target, boolean isUnlockedSlot, boolean isRu) {
        if (isUnlockedSlot && (target == null || target.isEmpty() || PrefsContract.VALUE_SAME_AS_LOCKED.equals(target))) {
            view.setText(isRu
                    ? "Как на заблокированном экране (по умолчанию)"
                    : "Same as locked screen (default)");
            return;
        }
        if (target == null || target.isEmpty()) {
            target = DEFAULT_WALLET_TARGET;
        }
        String nl = System.getProperty("line.separator");
        if (target.startsWith("shortcut:")) {
            String rest = target.substring("shortcut:".length());
            int slash = rest.indexOf('/');
            if (slash > 0) {
                String pkg = rest.substring(0, slash);
                String sid = rest.substring(slash + 1);
                try {
                    PackageManager pm = getPackageManager();
                    ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                    CharSequence label = pm.getApplicationLabel(ai);
                    view.setText(label + " [Shortcut: " + sid + "]" + nl + target);
                    return;
                } catch (PackageManager.NameNotFoundException ignored) {}
            }
            view.setText(target);
            return;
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
                "az.kapitalbank.mbanking",
                "az.pashapay.m10",
                "az.ibar.mobile",
                "az.leobank.app",
                "kz.kaspi.mobile",
                "com.huawei.wallet",
                "com.paypal.android.p2pmobile",
                "com.revolut.revolut"
        ));

        Set<String> candidatePkgs = new HashSet<>(nfcPackages);
        candidatePkgs.addAll(knownPayPkgs);

        List<ApplicationInfo> installedApps = pm.getInstalledApplications(0);
        String[] keywords = {"pay", "wallet", "bank", "card", "nfc", "sbp", "money", "cash"};
        for (ApplicationInfo app : installedApps) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0 && !nfcPackages.contains(app.packageName)) {
                continue;
            }
            String lowerPkg = app.packageName.toLowerCase(Locale.ROOT);
            String lowerLabel = pm.getApplicationLabel(app).toString().toLowerCase(Locale.ROOT);
            for (String kw : keywords) {
                if (lowerPkg.contains(kw) || lowerLabel.contains(kw)) {
                    candidatePkgs.add(app.packageName);
                    break;
                }
            }
        }

        for (String pkg : candidatePkgs) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                String appName = pm.getApplicationLabel(ai).toString();
                Drawable icon = pm.getApplicationIcon(ai);
                String tag = nfcPackages.contains(pkg) ? " [NFC Pay]" : "";

                Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
                if (launchIntent != null && launchIntent.getComponent() != null) {
                    String actName = launchIntent.getComponent().getClassName();
                    String target = pkg + "/" + actName;
                    if (!seenTargets.contains(target)) {
                        seenTargets.add(target);
                        result.add(new PayActivityEntry(appName + tag, target, icon));
                    }
                }

                collectAppShortcuts(pkg, appName, icon, result, seenTargets);

                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
                if (pi.activities != null) {
                    for (ActivityInfo actInfo : pi.activities) {
                        if (!actInfo.exported) continue;
                        String lowerAct = actInfo.name.toLowerCase(Locale.ROOT);
                        if (lowerAct.contains("pay") || lowerAct.contains("nfc")
                                || lowerAct.contains("qr") || lowerAct.contains("wallet")) {
                            String target = pkg + "/" + actInfo.name;
                            if (!seenTargets.contains(target)) {
                                seenTargets.add(target);
                                String shortAct = actInfo.name.substring(actInfo.name.lastIndexOf('.') + 1);
                                result.add(new PayActivityEntry(appName + " • " + shortAct, target, icon));
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return result;
    }

    private void collectAppShortcuts(String pkg, String appName, Drawable appIcon,
                                     List<PayActivityEntry> result, Set<String> seenTargets) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return;
        try {
            LauncherApps la = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
            if (la == null || !la.hasShortcutHostPermission()) return;

            LauncherApps.ShortcutQuery query = new LauncherApps.ShortcutQuery();
            query.setPackage(pkg);
            query.setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC
                    | LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                    | LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);

            List<ShortcutInfo> shortcuts = la.getShortcuts(query, Process.myUserHandle());
            if (shortcuts == null) return;

            for (ShortcutInfo si : shortcuts) {
                if (!si.isEnabled()) continue;
                CharSequence shortLabel = si.getShortLabel();
                CharSequence longLabel = si.getLongLabel();
                String labelStr = (shortLabel != null) ? shortLabel.toString()
                        : ((longLabel != null) ? longLabel.toString() : si.getId());

                String target = "shortcut:" + pkg + "/" + si.getId();
                if (!seenTargets.contains(target)) {
                    seenTargets.add(target);
                    Drawable sIcon = la.getShortcutIconDrawable(si, getResources().getDisplayMetrics().densityDpi);
                    if (sIcon == null) sIcon = appIcon;
                    result.add(new PayActivityEntry(appName + " ⚡ " + labelStr, target, sIcon));
                }
            }
        } catch (Throwable ignored) {
        }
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

    private void showPaymentActivityPicker(TextView currentAppView, boolean isUnlockedSlot, boolean isRu) {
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
                LinearLayout.LayoutParams.MATCH_PARENT, dp(340));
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
                .setTitle(isRu ? "Выберите оплату / ярлык" : "Choose payment / shortcut")
                .setView(container)
                .setNeutralButton(isRu ? "Ввести вручную" : "Enter manually",
                        (d, w) -> showManualTargetDialog(currentAppView, isUnlockedSlot, isRu))
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        String prefKey = isUnlockedSlot ? PrefsContract.KEY_TARGET_UNLOCKED : KEY_TARGET_PKG;
        listView.setOnItemClickListener((parent, view, position, id) -> {
            PayActivityEntry selected = itemsList.get(position);
            prefs.edit().putString(prefKey, selected.target).apply();
            updateTargetLabel(currentAppView, selected.target, isUnlockedSlot, isRu);
            dialog.dismiss();
            Toast.makeText(this, isRu ? "Цель сохранена" : "Target saved", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    private void showManualTargetDialog(TextView currentAppView, boolean isUnlockedSlot, boolean isRu) {
        String prefKey = isUnlockedSlot ? PrefsContract.KEY_TARGET_UNLOCKED : KEY_TARGET_PKG;
        String currentVal = prefs.getString(prefKey, DEFAULT_WALLET_TARGET);
        if (PrefsContract.VALUE_SAME_AS_LOCKED.equals(currentVal)) {
            currentVal = prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_TARGET);
        }

        final EditText input = new EditText(this);
        input.setHint("com.package/.PayActivity");
        input.setSingleLine(true);
        input.setText(currentVal);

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
                        prefs.edit().putString(prefKey, val).apply();
                        updateTargetLabel(currentAppView, val, isUnlockedSlot, isRu);
                        Toast.makeText(this, isRu ? "Цель сохранена" : "Target saved", Toast.LENGTH_SHORT).show();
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
