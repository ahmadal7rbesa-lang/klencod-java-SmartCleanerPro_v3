package com.smartcleaner.pro;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppsManagerActivity extends BaseScreenActivity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override protected String pageTitle() { return "التطبيقات المثبتة وأيقوناتها"; }
    @Override protected String actionText() { return "إلغاء تثبيت المحدد"; }

    @Override
    protected void startScan() {
        data.clear();
        adapter.notifyDataSetChanged();
        summaryView.setText("جاري قراءة التطبيقات والأيقونات والأحجام...");

        pool.execute(() -> {
            PackageManager pm = getPackageManager();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            List<EntryItem> list = new ArrayList<>();
            for (ApplicationInfo app : apps) {
                if (!AppCore.isUserInstalled(pm, app)) continue;
                String name = pm.getApplicationLabel(app).toString();
                Drawable icon = AppCore.loadIcon(this, app.packageName);
                long sz = AppCore.appSize(app);
                list.add(new EntryItem(name, app.packageName, app.sourceDir, sz, icon, app.packageName));
            }
            Collections.sort(list, (a, b) -> Long.compare(b.bytes, a.bytes));
            ui.post(() -> {
                data.addAll(list);
                adapter.notifyDataSetChanged();
                updateSummary();
            });
        });
    }

    @Override
    protected void runAction(List<EntryItem> picked) {
        for (EntryItem e : picked) {
            String pkg = (String) e.extra;
            if (pkg != null) {
                startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)));
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (adapter != null) startScan();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
