package com.smartcleaner.pro;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView permText, deviceReport;
    private Button grantBtn;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable cardShape(int color, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private Button menuCard(String title, String desc, int color, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(title + "\n" + desc);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setBackground(cardShape(color, 14));
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCore.styleWindow(this);
        super.onCreate(savedInstanceState);

        boolean dark = AppCore.isDark(this);
        int bg = dark ? 0xFF090D16 : 0xFFF1F5F9;
        int panel = dark ? 0xFF131B2E : 0xFFFFFFFF;
        int fg = dark ? 0xFFF8FAFC : 0xFF0F172A;

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        sv.addView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView appTitle = new TextView(this);
        appTitle.setText("المنظف الذكي");
        appTitle.setTextSize(25);
        appTitle.setTextColor(fg);
        appTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(appTitle);

        Button modeBtn = new Button(this);
        modeBtn.setText(dark ? "نهاري" : "ليلي");
        modeBtn.setTextColor(Color.WHITE);
        modeBtn.setBackground(cardShape(0xFF334155, 10));
        modeBtn.setOnClickListener(v -> {
            AppCore.setDark(this, !AppCore.isDark(this));
            recreate();
        });
        header.addView(modeBtn);
        root.addView(header);

        permText = new TextView(this);
        permText.setTextColor(fg);
        permText.setPadding(0, dp(12), 0, dp(6));
        root.addView(permText);

        grantBtn = new Button(this);
        grantBtn.setText("تفعيل صلاحية الوصول للملفات");
        grantBtn.setTextColor(Color.WHITE);
        grantBtn.setBackground(cardShape(0xFF059669, 12));
        grantBtn.setOnClickListener(v -> requestStorage());
        root.addView(grantBtn);

        deviceReport = new TextView(this);
        deviceReport.setTextColor(fg);
        deviceReport.setTextSize(14);
        deviceReport.setBackground(cardShape(panel, 14));
        deviceReport.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(10);
        rLp.bottomMargin = dp(6);
        deviceReport.setLayoutParams(rLp);
        root.addView(deviceReport);

        root.addView(menuCard(
                "1) معرض الصور المصغرة",
                "عرض الصور الحقيقية ومعاينتها وحماية المهم منها",
                0xFF0D9488,
                v -> {
                    Intent i = new Intent(this, MediaBrowserActivity.class);
                    i.putExtra(MediaBrowserActivity.EXTRA_KIND, MediaBrowserActivity.KIND_PHOTO);
                    startActivity(i);
                }
        ));

        root.addView(menuCard(
                "2) معرض الفيديوهات والتشغيل",
                "معاينة وتشغيل مقاطع الفيديو وحذف غير المرغوب",
                0xFF7C3AED,
                v -> {
                    Intent i = new Intent(this, MediaBrowserActivity.class);
                    i.putExtra(MediaBrowserActivity.EXTRA_KIND, MediaBrowserActivity.KIND_VIDEO);
                    startActivity(i);
                }
        ));

        root.addView(menuCard(
                "3) التطبيقات المثبتة وأيقوناتها",
                "عرض كل تطبيق مع أيقونته وحجمه وإلغاء التثبيت",
                0xFF2563EB,
                v -> startActivity(new Intent(this, AppsManagerActivity.class))
        ));

        root.addView(menuCard(
                "4) الملفات المكررة والمعاينة",
                "اكتشاف التكرار ومعاينة الملفات قبل الحذف",
                0xFFD97706,
                v -> startActivity(new Intent(this, DuplicateFinderActivity.class))
        ));

        root.addView(menuCard(
                "5) بقايا التطبيقات والملفات المؤقتة",
                "تنظيف المخلفات وملفات الكاش والـ APK القديمة",
                0xFFDC2626,
                v -> startActivity(new Intent(this, JunkCleanerActivity.class))
        ));

        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDashboard();
    }

    private void updateDashboard() {
        boolean ok = AppCore.hasStoragePermission(this);
        permText.setText(ok ? "حالة الصلاحية: مفعّلة وجاهزة للفحص" : "حالة الصلاحية: غير مفعّلة (اضغط الزر بالأسفل للتفعيل)");
        grantBtn.setVisibility(ok ? View.GONE : View.VISIBLE);
        deviceReport.setText(statsText());
    }

    private void requestStorage() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            requestPermissions(new String[]{
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 10);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        updateDashboard();
    }

    private String statsText() {
        String nl = System.lineSeparator();
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes();
        long free = fs.getAvailableBytes();
        int pct = total == 0 ? 0 : (int) (free * 100 / total);

        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);

        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        int bat = bm != null ? bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) : -1;

        return "حالة الجهاز الحالية" + nl + nl +
                "• الطراز: " + Build.MANUFACTURER + " " + Build.MODEL + nl +
                "• النظام: Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")" + nl +
                "• التخزين المتاح: " + AppCore.readableSize(free) + " من " + AppCore.readableSize(total) + " (" + pct + "%)" + nl +
                "• الذاكرة RAM: " + AppCore.readableSize(mi.availMem) + " متاح من " + AppCore.readableSize(mi.totalMem) + nl +
                "• البطارية: " + (bat >= 0 ? bat + "%" : "غير متاح");
    }
}