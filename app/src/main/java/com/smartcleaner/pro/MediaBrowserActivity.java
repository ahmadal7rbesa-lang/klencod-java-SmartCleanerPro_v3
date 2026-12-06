package com.smartcleaner.pro;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MediaBrowserActivity extends BaseScreenActivity {

    public static final String EXTRA_KIND = "kind";
    public static final String KIND_PHOTO = "photo";
    public static final String KIND_VIDEO = "video";

    private String kind = KIND_PHOTO;
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String k = getIntent().getStringExtra(EXTRA_KIND);
        if (KIND_VIDEO.equals(k)) kind = KIND_VIDEO;
        super.onCreate(savedInstanceState);
    }

    @Override protected String pageTitle() {
        return KIND_VIDEO.equals(kind) ? "معرض الفيديوهات والتشغيل" : "معرض الصور المصغرة";
    }

    @Override protected String actionText() { return "حذف المحدد"; }

    @Override
    protected void startScan() {
        data.clear();
        adapter.notifyDataSetChanged();
        summaryView.setText("جاري تحميل الصور المصغرة...");

        pool.execute(() -> {
            List<EntryItem> loaded = KIND_VIDEO.equals(kind) ? fetchVideos() : fetchPhotos();
            ui.post(() -> {
                data.addAll(loaded);
                adapter.notifyDataSetChanged();
                updateSummary();
            });
        });
    }

    private List<EntryItem> fetchPhotos() {
        List<EntryItem> out = new ArrayList<>();
        Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] cols = {MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATA, MediaStore.Images.Media.SIZE};
        try (Cursor c = getContentResolver().query(uri, cols, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String path = c.getString(1);
                    long sz = c.getLong(2);
                    if (path == null) continue;
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 8;
                    Bitmap b = BitmapFactory.decodeFile(path, o);
                    Drawable d = b != null ? new BitmapDrawable(getResources(), b) : null;
                    out.add(new EntryItem(name, path, path, sz, d, path));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    private List<EntryItem> fetchVideos() {
        List<EntryItem> out = new ArrayList<>();
        Uri uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] cols = {MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DATA, MediaStore.Video.Media.SIZE};
        try (Cursor c = getContentResolver().query(uri, cols, null, null, MediaStore.Video.Media.DATE_ADDED + " DESC")) {
            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String path = c.getString(1);
                    long sz = c.getLong(2);
                    if (path == null) continue;
                    Bitmap b = ThumbnailUtils.createVideoThumbnail(path, MediaStore.Video.Thumbnails.MINI_KIND);
                    Drawable d = b != null ? new BitmapDrawable(getResources(), b) : null;
                    out.add(new EntryItem(name, path, path, sz, d, path));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    @Override
    protected void onItemTap(int pos, EntryItem item) {
        if (KIND_VIDEO.equals(kind)) {
            VideoView vv = new VideoView(this);
            MediaController mc = new MediaController(this);
            mc.setAnchorView(vv);
            vv.setMediaController(mc);
            vv.setVideoPath(item.path);
            vv.start();

            new AlertDialog.Builder(this)
                    .setTitle("تشغيل ومعاينة الفيديو")
                    .setView(vv)
                    .setMessage(item.title)
                    .setPositiveButton(item.selected ? "إلغاء التحديد" : "تحديد للحذف", (d, w) -> {
                        vv.stopPlayback();
                        super.onItemTap(pos, item);
                    })
                    .setNegativeButton("إغلاق", (d, w) -> vv.stopPlayback())
                    .show();
        } else {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(BitmapFactory.decodeFile(item.path));
            iv.setAdjustViewBounds(true);

            new AlertDialog.Builder(this)
                    .setTitle("معاينة الصورة")
                    .setView(iv)
                    .setMessage(item.title + "\nالحجم: " + AppCore.readableSize(item.bytes))
                    .setPositiveButton(item.selected ? "إلغاء التحديد" : "تحديد للحذف", (d, w) -> super.onItemTap(pos, item))
                    .setNegativeButton("إغلاق", null)
                    .show();
        }
    }

    @Override
    protected void runAction(List<EntryItem> picked) {
        int del = 0;
        for (EntryItem e : picked) {
            if (e.path != null && !AppCore.isSafeLocked(this, e.path)) {
                File f = new File(e.path);
                if (f.exists() && f.delete()) {
                    try {
                        getContentResolver().delete(
                                KIND_VIDEO.equals(kind) ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                MediaStore.MediaColumns.DATA + "=?",
                                new String[]{e.path}
                        );
                    } catch (Exception ignored) {}
                    data.remove(e);
                    del++;
                }
            }
        }
        adapter.notifyDataSetChanged();
        updateSummary();
        Toast.makeText(this, "تم حذف " + del + " ملف", Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
