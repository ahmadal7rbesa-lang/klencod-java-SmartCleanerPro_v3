package com.smartcleaner.pro;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Environment;
import android.view.Window;
import android.view.WindowManager;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class AppCore {
    private static final String PREF = "smart_cleaner_cfg";
    private static final String KEY_DARK = "is_dark";
    private static final String KEY_SAFE = "safe_items";
    private static final ConcurrentHashMap<String, Drawable> ICONS = new ConcurrentHashMap<>();

    public static boolean hasStoragePermission(Context ctx) {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return ctx.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isDark(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_DARK, true);
    }

    public static void setDark(Context ctx, boolean dark) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_DARK, dark).apply();
    }

    public static void styleWindow(Activity act) {
        boolean dark = isDark(act);
        if (Build.VERSION.SDK_INT >= 21) {
            Window w = act.getWindow();
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            w.setStatusBarColor(dark ? 0xFF090D16 : 0xFFE2E8F0);
            w.setNavigationBarColor(dark ? 0xFF090D16 : 0xFFE2E8F0);
        }
    }

    public static boolean isSafeLocked(Context ctx, String path) {
        if (path == null) return false;
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Set<String> set = sp.getStringSet(KEY_SAFE, new HashSet<String>());
        if (set.contains(path)) return true;

        String low = path.toLowerCase(Locale.ROOT);
        return low.contains("/whatsapp/databases")
                || low.contains("/android/data")
                || low.endsWith(".nomedia");
    }

    public static void toggleSafeLock(Context ctx, String path) {
        if (path == null) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Set<String> set = new HashSet<>(sp.getStringSet(KEY_SAFE, new HashSet<String>()));
        if (set.contains(path)) set.remove(path);
        else set.add(path);
        sp.edit().putStringSet(KEY_SAFE, set).apply();
    }

    public static Drawable loadIcon(Context ctx, String pkg) {
        if (pkg == null) return null;
        Drawable d = ICONS.get(pkg);
        if (d != null) return d;
        try {
            d = ctx.getPackageManager().getApplicationIcon(pkg);
            ICONS.put(pkg, d);
            return d;
        } catch (Exception e) {
            return null;
        }
    }

    public static long appSize(ApplicationInfo info) {
        long sum = 0;
        if (info == null) return 0;
        if (info.sourceDir != null) {
            File f = new File(info.sourceDir);
            if (f.exists()) sum += f.length();
        }
        if (info.splitSourceDirs != null) {
            for (String s : info.splitSourceDirs) {
                File f = new File(s);
                if (f.exists()) sum += f.length();
            }
        }
        return sum;
    }

    public static long folderSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) total += folderSize(k);
        }
        return total;
    }

    public static boolean isUserInstalled(PackageManager pm, ApplicationInfo info) {
        if ((info.flags & ApplicationInfo.FLAG_SYSTEM) == 0) return true;
        try {
            PackageInfo pi = pm.getPackageInfo(info.packageName, 0);
            return pi != null && (info.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static String readableSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] u = {"B", "KB", "MB", "GB", "TB"};
        int idx = (int) (Math.log10(bytes) / Math.log10(1024));
        idx = Math.min(idx, u.length - 1);
        return String.format(Locale.US, "%.2f %s", bytes / Math.pow(1024, idx), u[idx]);
    }

    public static String hashSignature(File f) {
        long len = f.length();
        try (FileInputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.update(String.valueOf(len).getBytes("UTF-8"));
            byte[] buf = new byte[8192];
            int n = in.read(buf);
            if (n > 0) md.update(buf, 0, n);
            if (len > 16384) {
                in.getChannel().position(len - 8192);
                n = in.read(buf);
                if (n > 0) md.update(buf, 0, n);
            }
            byte[] dig = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return len + "_" + f.getName();
        }
    }
}
