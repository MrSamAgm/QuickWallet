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
    public static final String DEFAULT_WALLET_PKG = "com.google.android.apps.walletnfcrel";

    private SharedPreferences prefs;
    private boolean isXposedActive = false;

    private static class AppEntry {
        final String label;
        final String packageName;
        final Drawable icon;

        AppEntry(String label, String packageName, Drawable icon) {
            this.label = label;
            this.packageName = packageName;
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

        Context localizedContext = getLocalizedContext(savedLang);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(48), pad, pad);
        scrollView.addView(root);

        TextView titleView = new TextView(this);
        titleView.setText(localizedContext.getString(R.string.settings_title) + " (v1.1)");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        titleView.setTypeface(null, Typeface.BOLD);
        root.addView(titleView);

        TextView statusView = new TextView(this);
        statusView.setText(localizedContext.getString(isXposedActive ? R.string.status_active : R.string.status_inactive));
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusView.setTextColor(isXposedActive ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828"));
        statusView.setPadding(0, dp(6), 0, dp(14));
        root.addView(statusView);

        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setPadding(0, dp(4), 0, dp(8));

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
                localizedContext.getString(R.string.pref_enabled_title),
                localizedContext.getString(R.string.pref_enabled_desc),
                prefs.getBoolean(KEY_ENABLED, true),
                checked -> saveBool(KEY_ENABLED, checked, localizedContext));

        addDivider(root);

        addSwitchRow(root,
                localizedContext.getString(R.string.pref_locked_title),
                localizedContext.getString(R.string.pref_locked_desc),
                prefs.getBoolean(KEY_ALLOW_LOCKED, true),
                checked -> saveBool(KEY_ALLOW_LOCKED, checked, localizedContext));

        addDivider(root);

        addSwitchRow(root,
                localizedContext.getString(R.string.pref_vibrate_title),
                localizedContext.getString(R.string.pref_vibrate_desc),
                prefs.getBoolean(KEY_VIBRATE, true),
                checked -> saveBool(KEY_VIBRATE, checked, localizedContext));

        addDivider(root);

        TextView appTitle = new TextView(this);
        appTitle.setText(localizedContext.getString(R.string.pref_app_title));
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
        selectBtn.setText(localizedContext.getString(R.string.pref_app_select_btn));
        selectBtn.setOnClickListener(v -> showAppPicker(currentAppView, isRu, localizedContext));
        btnRow.addView(selectBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText(localizedContext.getString(R.string.pref_app_reset_btn));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        resetParams.setMarginStart(dp(8));
        resetBtn.setLayoutParams(resetParams);
        resetBtn.setOnClickListener(v -> {
            prefs.edit().putString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG).apply();
            updateAppLabel(currentAppView, DEFAULT_WALLET_PKG);
            Toast.makeText(this, localizedContext.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(resetBtn);

        root.addView(btnRow);
        setContentView(scrollView);
    }

    private Context getLocalizedContext(String lang) {
        if ("auto".equals(lang)) {
            return this;
        }
        Locale locale = new Locale(lang);
        Configuration config = new Configuration(getResources().getConfiguration());
        config.setLocale(locale);
        return createConfigurationContext(config);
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

    private void saveBool(String key, boolean value, Context localizedContext) {
        prefs.edit().putBoolean(key, value).apply();
        Toast.makeText(this, localizedContext.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show();
    }

    private void updateAppLabel(TextView view, String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            view.setText(label + "\n(" + pkg + ")");
        } catch (PackageManager.NameNotFoundException e) {
            view.setText(pkg);
        }
    }

    private List<AppEntry> loadLaunchableApps() {
        PackageManager pm = getPackageManager();
        List<AppEntry> result = new ArrayList<>();
        Set<String> seenPackages = new HashSet<>();

        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolveInfos = pm.queryIntentActivities(mainIntent, 0);
        for (ResolveInfo ri : resolveInfos) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (seenPackages.contains(pkg)) continue;
            seenPackages.add(pkg);

            String label = ri.loadLabel(pm).toString();
            Drawable icon = ri.loadIcon(pm);
            result.add(new AppEntry(label, pkg, icon));
        }

        if (result.isEmpty()) {
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            for (ApplicationInfo app : apps) {
                if (pm.getLaunchIntentForPackage(app.packageName) != null && !seenPackages.contains(app.packageName)) {
                    seenPackages.add(app.packageName);
                    result.add(new AppEntry(
                            pm.getApplicationLabel(app).toString(),
                            app.packageName,
                            pm.getApplicationIcon(app)));
                }
            }
        }

        Collections.sort(result, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return result;
    }

    private void showAppPicker(TextView currentAppView, boolean isRu, Context localizedContext) {
        List<AppEntry> allApps = loadLaunchableApps();
        List<AppEntry> filteredApps = new ArrayList<>(allApps);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(4));

        EditText searchInput = new EditText(this);
        searchInput.setHint(isRu ? "Поиск по названию или пакету..." : "Search by name or package...");
        searchInput.setSingleLine(true);
        container.addView(searchInput);

        if (allApps.isEmpty()) {
            TextView emptyHint = new TextView(this);
            emptyHint.setText(isRu
                    ? "Система скрыла список приложений. Выдайте модулю разрешение «Получение списка установленных приложений» в настройках HyperOS или введите пакет вручную ниже."
                    : "System blocked the app list. Grant 'Get installed apps' permission in HyperOS settings or enter package name manually below.");
            emptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            emptyHint.setPadding(0, dp(12), 0, dp(12));
            container.addView(emptyHint);
        }

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(340));
        listView.setLayoutParams(listParams);
        container.addView(listView);

        ArrayAdapter<AppEntry> adapter = new ArrayAdapter<AppEntry>(this, 0, filteredApps) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row;
                ImageView iconView;
                TextView titleTv;
                TextView pkgTv;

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

                    pkgTv = new TextView(SettingsActivity.this);
                    pkgTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    pkgTv.setAlpha(0.7f);
                    textCol.addView(pkgTv);

                    row.addView(textCol);
                } else {
                    row = (LinearLayout) convertView;
                    iconView = (ImageView) row.getChildAt(0);
                    LinearLayout textCol = (LinearLayout) row.getChildAt(1);
                    titleTv = (TextView) textCol.getChildAt(0);
                    pkgTv = (TextView) textCol.getChildAt(1);
                }

                AppEntry entry = getItem(position);
                if (entry != null) {
                    iconView.setImageDrawable(entry.icon);
                    titleTv.setText(entry.label);
                    pkgTv.setText(entry.packageName);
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
                filteredApps.clear();
                for (AppEntry item : allApps) {
                    if (item.label.toLowerCase(Locale.ROOT).contains(q)
                            || item.packageName.toLowerCase(Locale.ROOT).contains(q)) {
                        filteredApps.add(item);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(localizedContext.getString(R.string.dialog_select_app_title))
                .setView(container)
                .setNeutralButton(isRu ? "Ввести вручную" : "Enter manually", (d, w) -> showManualPackageDialog(currentAppView, isRu, localizedContext))
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry selected = filteredApps.get(position);
            prefs.edit().putString(KEY_TARGET_PKG, selected.packageName).apply();
            updateAppLabel(currentAppView, selected.packageName);
            Toast.makeText(this, localizedContext.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showManualPackageDialog(TextView currentAppView, boolean isRu, Context localizedContext) {
        final EditText input = new EditText(this);
        input.setHint("com.example.wallet");
        input.setSingleLine(true);
        input.setText(prefs.getString(KEY_TARGET_PKG, DEFAULT_WALLET_PKG));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
        wrap.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(isRu ? "Имя пакета приложения" : "App package name")
                .setView(wrap)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String pkg = input.getText().toString().trim();
                    if (!pkg.isEmpty()) {
                        prefs.edit().putString(KEY_TARGET_PKG, pkg).apply();
                        updateAppLabel(currentAppView, pkg);
                        Toast.makeText(this, localizedContext.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show();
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
