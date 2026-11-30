package io.github.mrsamagm.quickwallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SettingsActivity extends Activity {

    public static final String PREFS_NAME = "quickwallet_prefs";
    public static final String KEY_ENABLED = "module_enabled";
    public static final String KEY_ALLOW_LOCKED = "allow_locked_screen";
    public static final String KEY_VIBRATE = "vibrate_enabled";
    public static final String KEY_TARGET_PKG = "target_package";
    public static final String DEFAULT_WALLET_PKG = "com.google.android.apps.walletnfcrel";

    private SharedPreferences prefs;
    private boolean isXposedActive = false;

    @SuppressLint("WorldReadableFiles")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            prefs = getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
            isXposedActive = true;
        } catch (SecurityException e) {
            prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            isXposedActive = false;
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(48), pad, pad);
        scrollView.addView(root);

        // Заголовок
        TextView titleView = new TextView(this);
        titleView.setText(R.string.settings_title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        titleView.setTypeface(null, Typeface.BOLD);
        root.addView(titleView);

        // Статус модуля
        TextView statusView = new TextView(this);
        statusView.setText(isXposedActive ? R.string.status_active : R.string.status_inactive);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusView.setTextColor(isXposedActive ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828"));
        statusView.setPadding(0, dp(6), 0, dp(20));
        root.addView(statusView);

        // 1. Включение модуля
        addSwitchRow(root,
                getString(R.string.pref_enabled_title),
                getString(R.string.pref_enabled_desc),
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> saveBool(KEY_ENABLED, checked));

        addDivider(root);

        // 2. Работа на заблокированном экране
        addSwitchRow(root,
                getString(R.string.pref_locked_title),
                getString(R.string.pref_locked_desc),
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked));

        addDivider(root);

        // 3. Виброотклик
        addSwitchRow(root,
                getString(R.string.pref_vibrate_title),
                getString(R.string.pref_vibrate_desc),
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked));

        addDivider(root);

        // 4. Выбор приложения
        TextView appTitle = new TextView(this);
        appTitle.setText(R.string.pref_app_title);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setPadding(0, dp(8), 0, dp(4));
        root.addView(appTitle);

        TextView currentAppView = new TextView(this);
        currentAppView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        currentAppView.setPadding(0, 0, 0, dp(12));
        updateAppLabel(currentAppView, prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG));
        root.addView(currentAppView);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button selectBtn = new Button(this);
        selectBtn.setText(R.string.pref_app_select_btn);
        selectBtn.setOnClickListener(v -> showAppPicker(currentAppView));
        btnRow.addView(selectBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText(R.string.pref_app_reset_btn);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        resetParams.setMarginStart(dp(8));
        resetBtn.setLayoutParams(resetParams);
        resetBtn.setOnClickListener(v -> {
            prefs.edit().putString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG).apply();
            updateAppLabel(currentAppView, DEFAULT_WALLET_PKG);
            Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(resetBtn);

        root.addView(btnRow);
        setContentView(scrollView);
    }

    private void saveBool(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
        Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show();
    }

    private void updateAppLabel(TextView view, String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            view.setText(label + " (" + pkg + ")");
        } catch (PackageManager.NameNotFoundException e) {
            view.setText(pkg);
        }
    }

    private void showAppPicker(TextView currentAppView) {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> allApps = pm.getInstalledApplications(0);
        List<ApplicationInfo> launchableApps = new ArrayList<>();

        for (ApplicationInfo app : allApps) {
            if (pm.getLaunchIntentForPackage(app.packageName) != null) {
                launchableApps.add(app);
            }
        }

        Collections.sort(launchableApps, new Comparator<ApplicationInfo>() {
            @Override
            public int compare(ApplicationInfo a, ApplicationInfo b) {
                return pm.getApplicationLabel(a).toString()
                        .compareToIgnoreCase(pm.getApplicationLabel(b).toString());
            }
        });

        String[] items = new String[launchableApps.size()];
        for (int i = 0; i < launchableApps.size(); i++) {
            ApplicationInfo app = launchableApps.get(i);
            items[i] = pm.getApplicationLabel(app) + "\n" + app.packageName;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_select_app_title)
                .setItems(items, (dialog, which) -> {
                    String selectedPkg = launchableApps.get(which).packageName;
                    prefs.edit().putString(KEY_TARGET_PKG, selectedPkg).apply();
                    updateAppLabel(currentAppView, selectedPkg);
                    Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show();
                })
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
