package com.smartcleaner.pro;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseScreenActivity extends Activity {

    public static class EntryItem {
        public final String title;
        public final String sub;
        public final String path;
        public final long bytes;
        public final Drawable icon;
        public final Object extra;
        public boolean selected;

        public EntryItem(String title, String sub, String path, long bytes, Drawable icon, Object extra) {
            this.title = title;
            this.sub = sub;
            this.path = path;
            this.bytes = bytes;
            this.icon = icon;
            this.extra = extra;
        }
    }

    protected final List<EntryItem> data = new ArrayList<>();
    protected ListView listView;
    protected TextView summaryView;
    protected EntryAdapter adapter;

    protected int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    protected GradientDrawable roundedBox(int color, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCore.styleWindow(this);
        super.onCreate(savedInstanceState);

        boolean dark = AppCore.isDark(this);
        int bg = dark ? 0xFF090D16 : 0xFFF1F5F9;
        int card = dark ? 0xFF131B2E : 0xFFFFFFFF;
        int fg = dark ? 0xFFF8FAFC : 0xFF0F172A;
        int subFg = dark ? 0xFF94A3B8 : 0xFF475569;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        Button backBtn = new Button(this);
        backBtn.setText("رجوع");
        backBtn.setTextColor(Color.WHITE);
        backBtn.setBackground(roundedBox(0xFF334155, 10));
        backBtn.setOnClickListener(v -> finish());
        top.addView(backBtn);

        TextView head = new TextView(this);
        head.setText(pageTitle());
        head.setTextColor(fg);
        head.setTextSize(19);
        head.setPadding(dp(10), 0, dp(10), 0);
        head.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(head);

        Button allBtn = new Button(this);
        allBtn.setText("تحديد الكل");
        allBtn.setTextColor(Color.WHITE);
        allBtn.setBackground(roundedBox(0xFF0F766E, 10));
        allBtn.setOnClickListener(v -> toggleAll());
        top.addView(allBtn);

        root.addView(top);

        summaryView = new TextView(this);
        summaryView.setText("جاري الفحص...");
        summaryView.setTextColor(subFg);
        summaryView.setTextSize(13);
        summaryView.setPadding(dp(4), dp(10), dp(4), dp(10));
        root.addView(summaryView);

        listView = new ListView(this);
        listView.setDividerHeight(dp(8));
        listView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        adapter = new EntryAdapter(card, fg, subFg);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((p, v, pos, id) -> onItemTap(pos, data.get(pos)));
        root.addView(listView);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setPadding(0, dp(10), 0, 0);

        Button lockBtn = new Button(this);
        lockBtn.setText("قفل حماية / فك");
        lockBtn.setTextColor(Color.WHITE);
        lockBtn.setBackground(roundedBox(0xFF0284C7, 12));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(4);
        lockBtn.setLayoutParams(lp1);
        lockBtn.setOnClickListener(v -> toggleSafeSelected());
        bottom.addView(lockBtn);

        Button execBtn = new Button(this);
        execBtn.setText(actionText());
        execBtn.setTextColor(Color.WHITE);
        execBtn.setBackground(roundedBox(0xFFDC2626, 12));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.leftMargin = dp(4);
        execBtn.setLayoutParams(lp2);
        execBtn.setOnClickListener(v -> askConfirm());
        bottom.addView(execBtn);

        root.addView(bottom);
        setContentView(root);
        startScan();
    }

    protected void onItemTap(int pos, EntryItem item) {
        if (item.path != null && AppCore.isSafeLocked(this, item.path)) {
            Toast.makeText(this, "هذا العنصر محمي. اضغط (قفل حماية / فك) لإلغاء حمايته.", Toast.LENGTH_SHORT).show();
            return;
        }
        item.selected = !item.selected;
        adapter.notifyDataSetChanged();
        updateSummary();
    }

    private void toggleAll() {
        boolean select = false;
        for (EntryItem e : data) {
            if (e.path != null && AppCore.isSafeLocked(this, e.path)) continue;
            if (!e.selected) {
                select = true;
                break;
            }
        }
        for (EntryItem e : data) {
            if (e.path != null && AppCore.isSafeLocked(this, e.path)) continue;
            e.selected = select;
        }
        adapter.notifyDataSetChanged();
        updateSummary();
    }

    private void toggleSafeSelected() {
        int n = 0;
        for (EntryItem e : data) {
            if (e.selected && e.path != null) {
                AppCore.toggleSafeLock(this, e.path);
                e.selected = false;
                n++;
            }
        }
        adapter.notifyDataSetChanged();
        updateSummary();
        Toast.makeText(this, n > 0 ? "تم تحديث الحماية لـ " + n + " عنصر" : "حدد عنصراً أولاً", Toast.LENGTH_SHORT).show();
    }

    private void askConfirm() {
        List<EntryItem> picked = new ArrayList<>();
        long sum = 0;
        for (EntryItem e : data) {
            if (e.selected && (e.path == null || !AppCore.isSafeLocked(this, e.path))) {
                picked.add(e);
                sum += e.bytes;
            }
        }
        if (picked.isEmpty()) {
            Toast.makeText(this, "لم يتم تحديد عناصر قابلة للتنفيذ", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("تأكيد العملية")
                .setMessage("العناصر المحددة: " + picked.size() + "\nالحجم الإجمالي: " + AppCore.readableSize(sum) + "\nهل تريد المتابعة؟")
                .setPositiveButton("تنفيذ", (d, w) -> runAction(picked))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    protected void updateSummary() {
        long all = 0, sel = 0;
        int cnt = 0;
        for (EntryItem e : data) {
            all += e.bytes;
            if (e.selected) {
                cnt++;
                sel += e.bytes;
            }
        }
        summaryView.setText("الإجمالي: " + data.size() + " (" + AppCore.readableSize(all) + ") | المحدد: " + cnt + " (" + AppCore.readableSize(sel) + ")");
    }

    protected abstract String pageTitle();
    protected abstract String actionText();
    protected abstract void startScan();
    protected abstract void runAction(List<EntryItem> picked);

    protected class EntryAdapter extends BaseAdapter {
        private final int card, fg, subFg;

        EntryAdapter(int card, int fg, int subFg) {
            this.card = card;
            this.fg = fg;
            this.subFg = subFg;
        }

        @Override public int getCount() { return data.size(); }
        @Override public Object getItem(int i) { return data.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            EntryItem item = data.get(pos);
            boolean locked = item.path != null && AppCore.isSafeLocked(BaseScreenActivity.this, item.path);

            LinearLayout row = new LinearLayout(BaseScreenActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundedBox(card, 12));
            row.setPadding(dp(10), dp(10), dp(10), dp(10));

            CheckBox cb = new CheckBox(BaseScreenActivity.this);
            cb.setChecked(item.selected && !locked);
            cb.setEnabled(!locked);
            cb.setClickable(false);
            row.addView(cb);

            ImageView iv = new ImageView(BaseScreenActivity.this);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(46), dp(46));
            ivLp.setMargins(dp(8), 0, dp(8), 0);
            iv.setLayoutParams(ivLp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (item.icon != null) iv.setImageDrawable(item.icon);
            else iv.setImageResource(android.R.drawable.ic_menu_gallery);
            row.addView(iv);

            LinearLayout col = new LinearLayout(BaseScreenActivity.this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView t1 = new TextView(BaseScreenActivity.this);
            t1.setText(item.title + (locked ? " [محمي]" : ""));
            t1.setTextColor(locked ? 0xFF10B981 : fg);
            t1.setTextSize(15);
            col.addView(t1);

            TextView t2 = new TextView(BaseScreenActivity.this);
            t2.setText(item.sub + " • " + AppCore.readableSize(item.bytes));
            t2.setTextColor(subFg);
            t2.setTextSize(12);
            col.addView(t2);

            row.addView(col);
            return row;
        }
    }
}
