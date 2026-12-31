package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

/** One snapshot per preference change. Draw and input callbacks don't read storage. */
final class RadonStyle {
    static final String BAR = "rt_bar_transparency", ROUND = "rt_bar_radius", BLUR = "rt_bar_blur",
            ICONS = "rt_bar_icons", COMPACT = "rt_small_header", LIVE = "rt_hide_live",
            HEADER = "rt_header_transparency", FONT = "rt_small_font", SPEED = "rt_motion_speed";
    private static final int FONT_SIZE = 0x7e0c0610, WATCH = 0x7e0c0611, HIDDEN = 0x7e0c0612,
            SCALE = 0x7e0c0613, ORIGINAL = 0x7e0c0614;
    private static volatile RadonStyle current;
    static final String CORNERS = "rt_surface_corners", TRANSPARENCY = "rt_surface_transparency",
            FROST = "rt_sheet_blur", SPLASH = "rt_theme_splash";
    final int bar, radius, header, speed, corners, transparency;
    final boolean frost, splash;

    int surface(int colour) {
        return (colour & 0xFFFFFF) | (Math.round(255 * (100 - transparency) / 100f) << 24);
    }
    final boolean blur, icons, compact, hideLive, small;
    private RadonStyle(SharedPreferences prefs) {
        corners = read(prefs, CORNERS, 22, 32);
        transparency = read(prefs, TRANSPARENCY, 8, 55);
        frost = prefs == null || prefs.getBoolean(FROST, true);
        splash = prefs == null || prefs.getBoolean(SPLASH, true);
        bar = read(prefs, BAR, 0, 100);
        radius = read(prefs, ROUND, 16, 32);
        header = read(prefs, HEADER, 0, 100);
        speed = read(prefs, SPEED, 1, 3);
        blur = prefs != null && prefs.getBoolean(BLUR, true);
        icons = prefs != null && prefs.getBoolean(ICONS, false);
        compact = prefs != null && prefs.getBoolean(COMPACT, false);
        hideLive = prefs != null && prefs.getBoolean(LIVE, false);
        small = prefs != null && prefs.getBoolean(FONT, false);
    }
    private static int read(SharedPreferences p, String key, int fallback, int max) {
        return p == null ? fallback : Math.max(0, Math.min(max, p.getInt(key, fallback)));
    }
    static RadonStyle get() {
        RadonStyle value = current;
        if (value != null) return value;
        Context c = Margy.context();
        if (c == null) return new RadonStyle(null);
        return current = new RadonStyle(c.getSharedPreferences(Margy.PREFS, 0));
    }
    static void set(Context c, String key, Object value) {
        SharedPreferences p = c.getSharedPreferences(Margy.PREFS, 0);
        if (value instanceof Boolean) p.edit().putBoolean(key, (Boolean)value).apply();
        else p.edit().putInt(key, (Integer)value).apply();
        current = new RadonStyle(p);
        NavBar.feedChanged();
        for (View root : new java.util.ArrayList<>(windows.keySet())) {
            if (root != null) root.requestLayout();
        }
    }
    static void reset() { current = null; }

    static void chatSize(TextView t, float sp) {
        if (get().small) t.setTag(FONT_SIZE, TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, t.getResources().getDisplayMetrics()));
    }

    static void fonts(View v) {
        if (v == null || v.getVisibility() == View.GONE) return;
        if (v instanceof TextView) {
            TextView t = (TextView)v;
            Float base = (Float)t.getTag(FONT_SIZE);
            if (base == null && !get().small) return;
            if (base == null) {
                base = t.getTextSize();
                t.setTag(FONT_SIZE, base);
            }
            float size = get().small ? base * .9f : base;
            if (Math.abs(t.getTextSize() - size) > .5f) t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
            if (!get().small) t.setTag(FONT_SIZE, null);
        } else if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i = 0; i < group.getChildCount(); i++) fonts(group.getChildAt(i));
        }
    }

    private static final java.util.WeakHashMap<View,Boolean> windows = new java.util.WeakHashMap<>();
    static void attach(android.app.Activity activity) {
        View decor = activity.getWindow().getDecorView();
        if (decor.getTag(WATCH) != null || activity instanceof SettingsActivity) return;
        windows.put(decor, true);
        decor.setTag(WATCH, Boolean.TRUE);
        String pkg = activity.getPackageName();
        int top = activity.getResources().getIdentifier("v9j","id",pkg);
        int search = activity.getResources().getIdentifier("kgd","id",pkg);
        int shadow = activity.getResources().getIdentifier("title_shadow","id",pkg);
        int live = activity.getResources().getIdentifier("kga","id",pkg);
        int chat = activity.getResources().getIdentifier("e4l","id",pkg);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            boolean restoreChat, restoreHeader;
            public void onGlobalLayout() {
                RadonStyle s = get();
                if (chat != 0 && (s.small || restoreChat)) {
                    View messages = decor.findViewById(chat);
                    if (messages != null) {
                        fonts(messages);
                        restoreChat = s.small;
                    }
                }
                boolean custom = s.compact || s.hideLive || s.header != 0;
                if (top == 0) return;
                View row = decor.findViewById(top);
                if (!(row instanceof ViewGroup) || !row.isShown()) return;
                // Feed chrome also needs safe bounds with the Material restyler turned off.
                ViewGroup group = (ViewGroup) row;
                ViewGroup tabs = viewport(group, live, search);
                if (tabs != null) fitFeedHeader(group, tabs, live, search);
                if (!(custom || restoreHeader)) return;
                restoreHeader = custom;
                Object scale = row.getTag(SCALE);
                if (s.compact && scale == null) {
                    row.setTag(SCALE, new float[]{row.getScaleX(), row.getScaleY()});
                    row.setScaleX(.88f);
                    row.setScaleY(.88f);
                } else if (!s.compact && scale instanceof float[]) {
                    row.setScaleX(((float[])scale)[0]);
                    row.setScaleY(((float[])scale)[1]);
                    row.setTag(SCALE,null);
                }
                tint(row, s.header, false);
                if (shadow != 0) tint(decor.findViewById(shadow), s.header, true);
                View entry = live == 0 ? null : decor.findViewById(live);
                if (entry != null) liveButton(entry, live, s.hideLive);
                else liveButton(row, live, s.hideLive);
            }
        });
    }

    private static final int FEED_INSETS = 0x7e0c0615;

    static ViewGroup viewport(ViewGroup row, int liveId, int searchId) {
        ViewGroup widest = null;
        for (int i = 0; i < row.getChildCount(); i++) {
            View v = row.getChildAt(i);
            if (!(v instanceof ViewGroup) || v.getVisibility() != View.VISIBLE) continue;
            ViewGroup group = (ViewGroup)v;
            if (group.getChildCount() == 0 || (liveId != 0 && group.findViewById(liveId) != null)
                    || (searchId != 0 && group.findViewById(searchId) != null)) continue;
            if (widest == null || v.getWidth() > widest.getWidth()) widest = group;
        }
        return widest;
    }

    // Constrain the scrollable viewport, leaving TikTok in charge of tab widths and selection.
    static void fitFeedHeader(ViewGroup row, ViewGroup viewport, int liveId, int searchId) {
        if (row.getWidth() == 0 || viewport.getWidth() == 0 || !row.isShown()) return;
        FeedBounds saved = (FeedBounds) viewport.getTag(FEED_INSETS);
        if (saved == null) {
            saved = new FeedBounds(viewport);
            viewport.setTag(FEED_INSETS, saved);
        }
        saved.fit(row, viewport, liveId, searchId);
    }

    private static final class FeedBounds {
        final int left, right;
        final int[] xy = new int[2];
        float offset;

        FeedBounds(View view) {
            left = view.getPaddingLeft();
            right = view.getPaddingRight();
        }

        void fit(ViewGroup row, ViewGroup viewport, int liveId, int searchId) {
            android.graphics.Rect safe = SystemBars.safe(row.getRootWindowInsets());
            float density = row.getResources().getDisplayMetrics().density;
            int gap = Math.round(12 * density);
            row.getLocationInWindow(xy);
            // The host can reset translation on a tab or orientation change.
            if (row.getTranslationY() < -1f) return;
            if (row.getTranslationY() < offset - 1) offset = 0;
            float naturalTop = xy[1] - offset;
            float shift = Math.max(0, safe.top + Math.round(4 * density) - naturalTop);
            if (Math.abs(shift - offset) >= 1 && row.getTranslationY() >= offset - 1) {
                row.setTranslationY(row.getTranslationY() + shift - offset);
                offset = shift;
            }
            viewport.getLocationInWindow(xy);
            int x = xy[0], end = x + viewport.getWidth();
            int start = Math.max(left, safe.left + gap - x);
            int finish = Math.max(right, end + gap + safe.right - row.getRootView().getWidth());
            for (int id : new int[]{liveId, searchId}) {
                View icon = id == 0 ? null : row.getRootView().findViewById(id);
                if (icon == null || !icon.isShown() || icon.getWidth() == 0) continue;
                icon.getLocationInWindow(xy);
                int iconX = xy[0], iconY = xy[1];
                viewport.getLocationInWindow(xy);
                if (iconY >= xy[1] + viewport.getHeight() || iconY + icon.getHeight() <= xy[1]) continue;
                if (iconX + icon.getWidth() / 2 < (x + end) / 2)
                    start = Math.max(start, iconX + icon.getWidth() + gap + Math.round(6 * density) - x);
                else finish = Math.max(finish, end - iconX + gap);
                View edge = icon;
                while (edge.getParent() instanceof View && edge.getParent() != row)
                    edge = (View) edge.getParent();
                if (edge.getParent() == row && edge != viewport && edge.getZ() <= viewport.getZ())
                    edge.setZ(viewport.getZ() + density);
            }
            if (start + finish >= viewport.getWidth() - Math.round(48 * density)) return;
            viewport.setClipToPadding(true);
            if (start != viewport.getPaddingLeft() || finish != viewport.getPaddingRight())
                viewport.setPadding(start, viewport.getPaddingTop(), finish, viewport.getPaddingBottom());
        }
    }

    private static void tint(View v, int transparency, boolean shadow) {
        if (v == null) return;
        Drawable bg = shadow && v instanceof android.widget.ImageView
                ? ((android.widget.ImageView)v).getDrawable() : v.getBackground();
        if (bg == null) return;
        Integer original = (Integer)v.getTag(ORIGINAL);
        if (original == null && transparency == 0) return;
        if (original == null) {
            original = bg.getAlpha();
            v.setTag(ORIGINAL,original);
        }
        int alpha = original * (100 - transparency) / 100;
        if (bg.getAlpha() != alpha) bg.mutate().setAlpha(alpha);
        if (transparency == 0) v.setTag(ORIGINAL,null);
    }

    private static void liveButton(View v, int live, boolean hide) {
        CharSequence desc = v.getContentDescription();
        String text = desc == null ? "" : desc.toString().toLowerCase(java.util.Locale.ROOT);
        if (v.getTag(HIDDEN) != null || (live != 0 && v.getId() == live)
                || text.equals("live") || text.startsWith("live,") || text.startsWith("прямой эфир")
                || text.startsWith("прямые эфиры")) {
            if (hide && v.getVisibility() == View.VISIBLE) {
                v.setTag(HIDDEN, Boolean.TRUE);
                v.setVisibility(View.GONE);
            } else if (!hide && v.getTag(HIDDEN) != null) {
                v.setTag(HIDDEN,null);
                v.setVisibility(View.VISIBLE);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i = 0; i < group.getChildCount(); i++) liveButton(group.getChildAt(i),live,hide);
        }
    }
}
