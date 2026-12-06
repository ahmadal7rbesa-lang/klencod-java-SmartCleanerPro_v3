package com.smartcleaner.pro;

import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JunkCleanerActivity extends BaseScreenActivity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override protected String pageTitle() { return "بقايا التطبيقات والملفات المؤقتة"; }
    @Override protected String actionText() { return "تنظيف البقايا المحددة"; }

    @Override
    protected void startScan() {
        data.clear();
        adapter.notifyDataSetChanged();
        summaryView.setText("جاري فحص البقايا والملفات المؤقتة...");

        pool.execute(() -> {
            List<EntryItem> found = new ArrayList<>();
            scanDir(Environment.getExternalStorageDirectory(), found, 0);
            ui.post(() -> {
                data.addAll(found);
                adapter.notifyDataSetChanged();
                updateSummary();
            });
        });
    }

    private void scanDir(File dir, List<EntryItem> out, int depth) {
        if (dir == null || !dir.exists() || depth > 5) return;
        File[] list = dir.listFiles();
        if (list == null) return;

        for (File f : list) {
            String path = f.getAbsolutePath();
            if (AppCore.isSafeLocked(this, path)) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            boolean hit = n.equals("cache") || n.equals("temp") || n.equals("tmp")
                    || n.endsWith(".tmp") || n.endsWith(".temp") || n.endsWith(".log") || n.endsWith(".apk");
            if (hit) {
                long sz = f.isDirectory() ? AppCore.folderSize(f) : f.length();
                if (sz > 0) out.add(new EntryItem(f.getName(), f.getParent(), path, sz, null, f));
            } else if (f.isDirectory()) {
                scanDir(f, out, depth + 1);
            }
        }
    }

    @Override
    protected void runAction(List<EntryItem> picked) {
        int cleaned = 0;
        for (EntryItem e : picked) {
            File f = (File) e.extra;
            if (f != null && f.exists() && removeTree(f)) {
                data.remove(e);
                cleaned++;
            }
        }
        adapter.notifyDataSetChanged();
        updateSummary();
        Toast.makeText(this, "تم تنظيف " + cleaned + " عنصر", Toast.LENGTH_SHORT).show();
    }

    private boolean removeTree(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) removeTree(k);
        }
        return f.delete();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
