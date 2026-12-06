package com.smartcleaner.pro;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DuplicateFinderActivity extends BaseScreenActivity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override protected String pageTitle() { return "الملفات المكررة والمعاينة"; }
    @Override protected String actionText() { return "حذف المكرر المحدد"; }

    @Override
    protected void startScan() {
        data.clear();
        adapter.notifyDataSetChanged();
        summaryView.setText("جاري البحث عن الملفات المكررة ومقارنتها بالأصل...");

        pool.execute(() -> {
            Map<String, List<File>> groups = new HashMap<>();
            walk(Environment.getExternalStorageDirectory(), groups);
            List<EntryItem> dups = new ArrayList<>();
            for (List<File> grp : groups.values()) {
                if (grp.size() > 1) {
                    File original = grp.get(0);
                    String origPath = original.getAbsolutePath();
                    int totalCopies = grp.size();
                    for (int i = 1; i < grp.size(); i++) {
                        File f = grp.get(i);
                        String subInfo = "نسخة " + (i + 1) + " من " + totalCopies
                                + " | النسخة الأصلية: " + origPath
                                + " | المكرر: " + f.getAbsolutePath();
                        dups.add(new EntryItem(f.getName(), subInfo, f.getAbsolutePath(), f.length(), previewThumb(f), f));
                    }
                }
            }
            ui.post(() -> {
                data.addAll(dups);
                adapter.notifyDataSetChanged();
                updateSummary();
            });
        });
    }

    private void walk(File dir, Map<String, List<File>> groups) {
        if (dir == null || !dir.exists()) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (!n.startsWith(".") && !n.equals("android")) walk(f, groups);
            } else if (f.length() > 10240) {
                String sig = AppCore.hashSignature(f);
                groups.computeIfAbsent(sig, k -> new ArrayList<>()).add(f);
            }
        }
    }

    private Drawable previewThumb(File f) {
        String n = f.getName().toLowerCase(Locale.ROOT);
        if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (b != null) return new BitmapDrawable(getResources(), b);
        }
        return null;
    }

    @Override
    protected void onItemTap(int pos, EntryItem item) {
        File f = (File) item.extra;
        if (f != null && previewThumb(f) != null) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath()));
            iv.setAdjustViewBounds(true);

            new AlertDialog.Builder(this)
                    .setTitle("معاينة الملف المكرر")
                    .setView(iv)
                    .setMessage(item.sub + "\nالحجم: " + AppCore.readableSize(f.length()))
                    .setPositiveButton(item.selected ? "إلغاء التحديد" : "تحديد للحذف", (d, w) -> super.onItemTap(pos, item))
                    .setNegativeButton("إغلاق", null)
                    .show();
        } else {
            super.onItemTap(pos, item);
        }
    }

    @Override
    protected void runAction(List<EntryItem> picked) {
        int del = 0;
        for (EntryItem e : picked) {
            File f = (File) e.extra;
            if (f != null && f.exists() && !AppCore.isSafeLocked(this, f.getAbsolutePath()) && f.delete()) {
                data.remove(e);
                del++;
            }
        }
        adapter.notifyDataSetChanged();
        updateSummary();
        Toast.makeText(this, "تم حذف " + del + " ملف مكرر", Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
