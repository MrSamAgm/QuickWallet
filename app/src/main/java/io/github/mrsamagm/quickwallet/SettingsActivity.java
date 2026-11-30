package io.github.mrsamagm.quickwallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
    public static final String KEY_TARGET_ACTIVITY = "target_activity";
    public static final String KEY_APP_LANG = "app_language";

    public static final String DEFAULT_WALLET_PKG = "com.google.android.apps.walletnfcrel";
    public static final String DEFAULT_WALLET_ACTIVITY = "com.google.android.apps.wallet.pmode.PresentationModeActivity";

    private static final Set<String> KNOWN_PAYMENT_PACKAGES = new HashSet<>(Arrays.asList(
            "com.google.android.apps.walletnfcrel",
            "ru.nspk.mirpay",
            "ru.nspk.sbpay",
            "ru.sberbankmobile",
            "com.idamob.tinkoff.android",
            "ru.alfabank.mobile.android",
            "ru.vtb24.mobilebanking.android",
            "ru.gazprombank.android.mobilebank.app",
            "ru.raiffeisennews",
            "ru.yoo.money",
            "com.samsung.android.spay",
            "com.miui.tsmclient",
            "ru.ozon.fintech.finance",
            "ru.mts.money",
            "ru.sovcombank.halva",
            "ru.psbank.mobile",
            "ru.openbank.mobile",
            "ru.rosbank.android",
            "ru.homecredit.mycredit",
            "ru.pochtabank.mobile",
            "com.yandex.bank"
    ));

    private SharedPreferences prefs;
    private boolean isXposedActive = false;

    private static class PaymentEntry {
        final String appLabel;
        final String activityTitle;
        final String packageName;
        final String activityName;
        final Drawable icon;

        PaymentEntry(String appLabel, String activityTitle, String packageName, String activityName, Drawable icon) {
            this.appLabel = appLabel;
            this.activityTitle = activityTitle;
            this.packageName = packageName;
            this.activityName = activityName;
            this.icon = icon;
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

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setFitsSystemWindows(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(84), pad, pad);
        scrollView.addView(root);

        TextView titleView = new TextView(this);
        titleView.setText(isRu ? "Настройки QuickWallet" : "QuickWallet Settings");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        titleView.setTypeface(null, Typeface.BOLD);
        root.addView(titleView);

        if (!isXposedActive) {
            TextView statusView = new TextView(this);
            statusView.setText(isRu
                    ? "Модуль не активен! Включите его в LSPosed и перезагрузите устройство."
                    : "Module is not active! Enable it in LSPosed and reboot.");
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            statusView.setTextColor(Color.parseColor("#C62828"));
            statusView.setPadding(0, dp(6), 0, dp(10));
            root.addView(statusView);
        }

        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(10), 0, dp(8));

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
        root.addView(langRow);

        addDivider(root);

        addSwitchRow(root,
                isRu ? "Включить модуль" : "Enable module",
                isRu ? "Перехватывать двойное нажатие кнопки питания" : "Intercept double-press of the power button",
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> saveBool(KEY_ENABLED, checked, isRu));

        addDivider(root);

        addSwitchRow(root,
                isRu ? "Работать на заблокированном / выключенном экране" : "Work on locked / off screen",
                isRu ? "Разбудить экран, запросить разблокировку и сразу открыть кошелёк" : "Wake screen, prompt unlock and launch wallet automatically",
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, isRu));

        addDivider(root);

        addSwitchRow(root,
                isRu ? "Виброотклик" : "Haptic feedback",
                isRu ? "Короткая вибрация при срабатывании и разблокировке" : "Short vibration on trigger and unlock",
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, isRu));

        addDivider(root);

        TextView appTitle = new TextView(this);
        appTitle.setText(isRu ? "Платёжная Activity / кошелёк" : "Target payment Activity / wallet");
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setPadding(0, dp(8), 0, dp(4));
        root.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        currentAppView.setPadding(0, 0, 0, dp(12));
        updateTargetLabel(currentAppView,
                prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG),
                prefs.getString(KEY_TARGET_ACTIVITY, DEFAULT_WALLET_ACTIVITY));
        root.addView(currentAppView);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button selectBtn = new Button(this);
        selectBtn.setText(isRu ? "Выбрать оплату" : "Select payment");
        selectBtn.setOnClickListener(v -> showPaymentPicker(currentAppView, isRu));
        btnRow.addView(selectBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText(isRu ? "Google Кошелёк" : "Google Wallet");
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        resetParams.setMarginStart(dp(8));
        resetBtn.setLayoutParams(resetParams);
        resetBtn.setOnClickListener(v -> {
            prefs.edit()
                    .putString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG)
                    .putString(KEY_TARGET_ACTIVITY, DEFAULT_WALLET_ACTIVITY)
                    .apply();
            updateTargetLabel(currentAppView, DEFAULT_WALLET_PKG, DEFAULT_WALLET_ACTIVITY);
            Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(resetBtn);

        root.addView(btnRow);
        setContentView(scrollView);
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

    private void updateTargetLabel(TextView view, String pkg, String activity) {
        String appName = pkg;
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            appName = pm.getApplicationLabel(ai).toString();
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        if (activity != null && !activity.isEmpty()) {
            String shortAct = activity.startsWith(pkg) ? activity.substring(pkg.length()) : activity;
            view.setText(appName + "\n" + pkg + " / " + shortAct);
        } else {
            view.setText(appName + "\n(" + pkg + ")");
        }
    }

    private Set<String> detectPaymentPackages(PackageManager pm) {
        Set<String> packages = new HashSet<>();

        // 1. Все приложения с NFC HCE сервисами (HostApduService)
        Intent hceIntent = new Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE");
        List<ResolveInfo> hceServices = pm.queryIntentServices(hceIntent, 0);
        for (ResolveInfo ri : hceServices) {
            if (ri.serviceInfo != null) {
                packages.add(ri.serviceInfo.packageName);
            }
        }

        // 2. Известные банки и платёжные сервисы, если установлены
        for (String knownPkg : KNOWN_PAYMENT_PACKAGES) {
            try {
                pm.getPackageInfo(knownPkg, 0);
                packages.add(knownPkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }

        return packages;
    }

    private boolean isPaymentRelatedActivity(String clsName) {
        String lower = clsName.toLowerCase(Locale.ROOT);
        return lower.contains("pay")
                || lower.contains("wallet")
                || lower.contains("nfc")
                || lower.contains("card")
                || lower.contains("qr")
                || lower.contains("sbp")
                || lower.contains("pmode")
                || lower.contains("quickdraw")
                || lower.contains("payment")
                || lower.contains("transfer");
    }

    private List<PaymentEntry> loadPaymentActivities() {
        PackageManager pm = getPackageManager();
        List<PaymentEntry> result = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        Set<String> paymentPackages = detectPaymentPackages(pm);

        for (String pkg : paymentPackages) {
            String appLabel = pkg;
            Drawable appIcon = null;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                appLabel = pm.getApplicationLabel(ai).toString();
                appIcon = pm.getApplicationIcon(ai);
            } catch (PackageManager.NameNotFoundException ignored) {
            }

            // Для Google Wallet сразу добавляем быстрый PresentationMode
            if (DEFAULT_WALLET_PKG.equals(pkg)) {
                String key = pkg + "/" + DEFAULT_WALLET_ACTIVITY;
                seenKeys.add(key);
                result.add(new PaymentEntry(
                        appLabel,
                        "Quick Payment (PresentationMode)",
                        pkg,
                        DEFAULT_WALLET_ACTIVITY,
                        appIcon));
            }

            // Добавляем главный экран запуска банковского/платёжного приложения
            Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
            if (launchIntent != null && launchIntent.getComponent() != null) {
                String mainAct = launchIntent.getComponent().getClassName();
                String key = pkg + "/" + mainAct;
                if (!seenKeys.contains(key)) {
                    seenKeys.add(key);
                    result.add(new PaymentEntry(
                            appLabel,
                            "Main Screen (" + getSimpleClassName(mainAct) + ")",
                            pkg,
                            mainAct,
                            appIcon));
                }
            }

            // Сканируем экспортированные платёжные Activity внутри пакета
            try {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
                if (pi.activities != null) {
                    for (ActivityInfo act : pi.activities) {
                        if (!act.exported) continue;
                        if (!isPaymentRelatedActivity(act.name)) continue;

                        String key = pkg + "/" + act.name;
                        if (seenKeys.contains(key)) continue;
                        seenKeys.add(key);

                        CharSequence actLabel = act.loadLabel(pm);
                        String title = (actLabel != null && !actLabel.toString().equals(appLabel))
                                ? actLabel + " (" + getSimpleClassName(act.name) + ")"
                                : getSimpleClassName(act.name);

                        result.add(new PaymentEntry(
                                appLabel,
                                title,
                                pkg,
                                act.name,
                                appIcon));
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        Collections.sort(result, new Comparator<PaymentEntry>() {
            @Override
            public int compare(PaymentEntry a, PaymentEntry b) {
                int c = a.appLabel.compareToIgnoreCase(b.appLabel);
                if (c != 0) return c;
                return a.activityTitle.compareToIgnoreCase(b.activityTitle);
            }
        });
        return result;
    }

    private String getSimpleClassName(String fullClassName) {
        int lastDot = fullClassName.lastIndexOf('.');
        return (lastDot >= 0 && lastDot < fullClassName.length() - 1)
                ? fullClassName.substring(lastDot + 1)
                : fullClassName;
    }

    private void showPaymentPicker(TextView currentAppView, boolean isRu) {
        List<PaymentEntry> allEntries = loadPaymentActivities();
        List<PaymentEntry> filteredEntries = new ArrayList<>(allEntries);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(4));

        EditText searchInput = new EditText(this);
        searchInput.setHint(isRu ? "Поиск банка или Activity..." : "Search bank or Activity...");
        searchInput.setSingleLine(true);
        container.addView(searchInput);

        if (allEntries.isEmpty()) {
            TextView emptyHint = new TextView(this);
            emptyHint.setText(isRu
                    ? "Платёжные приложения не найдены. Выдайте разрешение «Получение списка установленных приложений» в настройках HyperOS или введите пакет/активити вручную."
                    : "No payment apps found. Grant 'Get installed apps' permission in HyperOS settings or enter package/activity manually.");
            emptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            emptyHint.setPadding(0, dp(12), 0, dp(12));
            container.addView(emptyHint);
        }

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(360));
        listView.setLayoutParams(listParams);
        container.addView(listView);

        ArrayAdapter<PaymentEntry> adapter = new ArrayAdapter<PaymentEntry>(this, 0, filteredEntries) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row;
                ImageView iconView;
                TextView titleTv;
                TextView subTv;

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

                    subTv = new TextView(SettingsActivity.this);
                    subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    subTv.setAlpha(0.75f);
                    textCol.addView(subTv);

                    row.addView(textCol);
                } else {
                    row = (LinearLayout) convertView;
                    iconView = (ImageView) row.getChildAt(0);
                    LinearLayout textCol = (LinearLayout) row.getChildAt(1);
                    titleTv = (TextView) textCol.getChildAt(0);
                    subTv = (TextView) textCol.getChildAt(1);
                }

                PaymentEntry entry = getItem(position);
                if (entry != null) {
                    if (entry.icon != null) {
                        iconView.setImageDrawable(entry.icon);
                    }
                    titleTv.setText(entry.appLabel + " — " + entry.activityTitle);
                    subTv.setText(entry.packageName + "/" + entry.activityName);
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
                filteredEntries.clear();
                for (PaymentEntry item : allEntries) {
                    if (item.appLabel.toLowerCase(Locale.ROOT).contains(q)
                            || item.activityTitle.toLowerCase(Locale.ROOT).contains(q)
                            || item.packageName.toLowerCase(Locale.ROOT).contains(q)
                            || item.activityName.toLowerCase(Locale.ROOT).contains(q)) {
                        filteredEntries.add(item);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isRu ? "Выберите оплату / банк" : "Choose payment / bank")
                .setView(container)
                .setNeutralButton(isRu ? "Ввести вручную" : "Enter manually", (d, w) -> showManualDialog(currentAppView, isRu))
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            PaymentEntry selected = filteredEntries.get(position);
            prefs.edit()
                    .putString(KEY_TARGET_PKG, selected.packageName)
                    .putString(KEY_TARGET_ACTIVITY, selected.activityName)
                    .apply();
            updateTargetLabel(currentAppView, selected.packageName, selected.activityName);
            Toast.makeText(this, isRu ? "Настройки применены" : "Settings applied", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showManualDialog(TextView currentAppView, boolean isRu) {
        final EditText input = new EditText(this);
        input.setHint("com.package.name/com.package.name.PayActivity");
        input.setSingleLine(true);

        String curPkg = prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG);
        String curAct = prefs.getString(KEY_TARGET_ACTIVITY, DEFAULT_WALLET_ACTIVITY);
        input.setText((curAct != null && !curAct.isEmpty()) ? (curPkg + "/" + curAct) : curPkg);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
        wrap.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Пакет или Пакет/Activity" : "Package or Package/Activity")
                .setView(wrap)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (!raw.isEmpty()) {
                        String pkg = raw;
                        String act = "";
                        int slashIdx = raw.indexOf('/');
                        if (slashIdx > 0) {
                            pkg = raw.substring(0, slashIdx).trim();
                            act = raw.substring(slashIdx + 1).trim();
                            if (act.startsWith(".")) {
                                act = pkg + act;
                            }
                        }
                        prefs.edit()
                                .putString(KEY_TARGET_PKG, pkg)
                                .putString(KEY_TARGET_ACTIVITY, act)
                                .apply();
                        updateTargetLabel(currentAppView, pkg, act);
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
