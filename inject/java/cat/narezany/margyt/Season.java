package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import dalvik.system.DexClassLoader;

public final class Season {
    private Season() {}

    private static final String PREFS = "margyt_season", INFO = "info", NEXT = "next", CLOSED = "closed_";
    private static final long SOON = 5 * 60_000L, LATE = 6 * 3600_000L;
    private static volatile JSONObject info;
    private static volatile boolean read, asking;

    private static SharedPreferences prefs() { return Margy.context().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static JSONObject info() {
        if (!read) {
            try {
                String kept = prefs().getString(INFO, "");
                info = kept.isEmpty() ? null : new JSONObject(kept);
            } catch (Throwable error) {
                info = null;
            }
            read = true;
        }
        return info;
    }

    static boolean open() { return !Version.LITE && info() != null; }

    static boolean expired() {
        JSONObject one = info();
        return one == null || System.currentTimeMillis() / 1000 >= one.optLong("until", 0);
    }

    static String id() {
        JSONObject one = info();
        return one == null ? "" : one.optString("id");
    }

    static String said(String key) {
        JSONObject one = info();
        JSONObject words = one == null ? null : one.optJSONObject(key);
        if (words == null) return "";
        return words.optString(Text.pick("ru", "uk", "en"), words.optString("ru"));
    }

    static String title() { return said("title"); }
    static String note() { return said("note"); }

    static void sync(final Context context, final Runnable changed) {
        if (Version.LITE || asking) return;
        final long now = System.currentTimeMillis();
        try {
            long next = prefs().getLong(NEXT, 0);
            if (now < next && next - now <= LATE) return;
        } catch (Throwable error) {
            return;
        }
        asking = true;
        Net.away("season", () -> {
            boolean moved = false;
            try {
                JSONObject ask = new JSONObject().put("mod", Version.MOD);
                String uid = Account.id(), token = Mine.token();
                if (uid != null && token.length() > 0) ask.put("uid", uid).put("token", token);
                Net.Said got = Net.talk(Badges.SERVER + "/season", ask.toString());
                if (got.ok()) {
                    JSONObject all = new JSONObject(got.body), one = all.optJSONObject("season");
                    if (one != null && !valid(one)) {
                        HookStatus.missing("season", one.optString("id"), "bad signature");
                        one = null;
                    }
                    String fresh = one == null ? "" : one.toString();
                    SharedPreferences p = prefs();
                    moved = !fresh.equals(p.getString(INFO, ""));
                    p.edit().putString(INFO, fresh).putLong(NEXT, now + Math.max(SOON, Math.min(LATE, all.optLong("again", 3600) * 1000))).apply();
                    info = one;
                    read = true;
                } else {
                    prefs().edit().putLong(NEXT, now + SOON).apply();
                }
            } catch (Throwable error) {
                Diary.note("season: " + error);
            } finally {
                asking = false;
            }
            if (moved) {
                SettingsActivity.forgetShelves();
                if (changed != null) new Handler(Looper.getMainLooper()).post(changed);
            }
        });
    }

    private static boolean valid(JSONObject one) {
        String id = one.optString("id"), version = one.optString("version"), sha = one.optString("sha256");
        return id.matches("[a-z0-9]{1,32}") && version.matches("[0-9A-Za-z.]{1,16}") && sha.matches("[0-9a-f]{64}")
                && one.optString("url").startsWith("https://")
                && Patches.signed("margyt-season\n1\n" + id + "\n" + version + "\n" + sha, one.optString("sig"));
    }

    static void play(Context c) {
        try {
            if (!Proof.proved()) {
                Popup.ask(c, Text.pick("Сначала подтверди аккаунт", "Спочатку підтверди акаунт", "Verify your account first"),
                        Text.pick("На праздник пускают только с подтверждённым аккаунтом TikTok, как и за значками. Это минута: мод проверит, что аккаунт твой.", "На свято пускають тільки з підтвердженим акаунтом TikTok, як і по значки. Це хвилина: мод перевірить, що акаунт твій.", "The party lets in only verified TikTok accounts, as the badges do. It takes a minute: the mod checks the account is yours."),
                        Text.pick("Подтвердить", "Підтвердити", "Verify"), () -> go(c, new Intent(c, SettingsActivity.class).putExtra("margyt_prove", true)),
                        Text.CANCEL, null, null, null);
                return;
            }
            go(c, new Intent(c, SeasonActivity.class));
        } catch (Throwable error) {
            Diary.note("season: " + error);
        }
    }

    private static void go(Context c, Intent i) {
        if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    static File folder(Context c) {
        JSONObject one = info();
        return new File(new File(c.getFilesDir(), "margyt_season"), one.optString("id") + "-" + one.optString("version"));
    }

    static boolean ready(Context c) {
        try {
            byte[] mark = Net.read(new File(folder(c), "ok"));
            return mark != null && new String(mark, "UTF-8").equals(info().optString("sha256"));
        } catch (Throwable error) {
            return false;
        }
    }

    static void fetch(Context c, IntConsumer percent) throws Exception {
        JSONObject one = info();
        if (one == null || !valid(one)) throw new IOException("no season");
        File home = folder(c), zip = new File(c.getCacheDir(), "season.zip");
        try {
            if (!Net.download(one.optString("url"), zip, (done, got, total) -> percent.accept(done))) throw new IOException("download");
            byte[] raw = Net.read(zip);
            if (raw == null || !PluginAudit.sha256(raw).toLowerCase(Locale.ROOT).equals(one.optString("sha256"))) throw new IOException("file does not match");
            wipe(home.getParentFile());
            if (!home.mkdirs()) throw new IOException("no folder");
            unpack(zip, home);
            try (OutputStream mark = new FileOutputStream(new File(home, "ok"))) {
                mark.write(one.optString("sha256").getBytes("UTF-8"));
            }
        } finally {
            zip.delete();
        }
    }

    private static void unpack(File zip, File home) throws IOException {
        String root = home.getCanonicalPath() + File.separator;
        byte[] part = new byte[65536];
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(zip))) {
            for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
                if (e.isDirectory()) continue;
                File to = new File(home, e.getName());
                if (!to.getCanonicalPath().startsWith(root)) throw new IOException("bad name");
                to.getParentFile().mkdirs();
                try (OutputStream out = new FileOutputStream(to)) {
                    for (int n = in.read(part); n > 0; n = in.read(part)) out.write(part, 0, n);
                }
                if (e.getName().endsWith(".dex")) to.setReadOnly();
            }
        }
    }

    private static void wipe(File what) {
        File[] inside = what.listFiles();
        if (inside != null) for (File one : inside) wipe(one);
        what.delete();
    }

    static SeasonGame load(Context c) throws Exception {
        File home = folder(c), dex = new File(home, "game.dex");
        dex.setReadOnly();
        byte[] entry = Net.read(new File(home, "entry"));
        ClassLoader loader = new DexClassLoader(dex.getPath(), null, null, Season.class.getClassLoader());
        return (SeasonGame) loader.loadClass(new String(entry, "UTF-8").trim()).getDeclaredConstructor().newInstance();
    }

    static void finish(final Consumer<String> answer) {
        final String uid = Account.id(), token = Mine.token();
        if (uid == null || token.length() == 0) {
            answer.accept(said("prove"));
            return;
        }
        Net.away("season: finish", () -> {
            String words = said("failed");
            try {
                Net.Said got = Net.talk(Badges.SERVER + "/season/finish", new JSONObject().put("uid", uid).put("token", token).put("id", id()).toString());
                JSONObject body = new JSONObject(got.body);
                if (got.ok()) {
                    if (body.has("badges")) Mine.read(body);
                    words = said(body.optBoolean("trial") ? "trial" : "done");
                } else if (got.code == 410) {
                    words = said("late");
                } else if (got.code == 403) {
                    words = said("prove");
                }
            } catch (Throwable error) {
                Diary.note("season finish: " + error);
            }
            final String last = words;
            new Handler(Looper.getMainLooper()).post(() -> answer.accept(last));
        });
    }

    private static String letterId() { return "season-" + id(); }

    static void invitation(java.util.List<Mailbox.Letter> out) {
        if (!open() || expired()) return;
        long when = info().optLong("from") * 1000;
        Mailbox.Letter one = new Mailbox.Letter(letterId(), said("mail"), null, Text.pick("Нарезанный", "Нарізаний", "Narezany"), when);
        int at = 0;
        while (at < out.size() && out.get(at).sent > when) at++;
        out.add(at, one);
    }

    static boolean opened(Activity a, String id) {
        if (!open() || !letterId().equals(id)) return false;
        postcard(a);
        return true;
    }

    private static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    private static Bitmap stamp() {
        try {
            byte[] raw = Base64.decode(info().optString("stamp"), Base64.DEFAULT);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            return BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
        } catch (Throwable error) {
            return null;
        }
    }

    static View letter(final Activity a) {
        if (!open() || expired()) return null;
        final String key = CLOSED + id();
        try {
            if (prefs().getBoolean(key, false)) return null;
        } catch (Throwable ignored) {
        }
        final FrameLayout card = new FrameLayout(a);
        card.addView(new Envelope(a, hand(a), stamp(), info().optString("date"), Text.pick("Тебе письмо", "Тобі лист", "You've got a letter"),
                Text.pick("от Нарезанного", "від Нарізаного", "from Narezany")), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 118)));
        TextView close = new TextView(a);
        close.setText("✕");
        close.setTextSize(14);
        close.setTextColor(0x99403A30);
        close.setGravity(Gravity.CENTER);
        close.setContentDescription(Text.pick("Убрать письмо", "Прибрати лист", "Put the letter away"));
        card.addView(close, new FrameLayout.LayoutParams(dp(a, 36), dp(a, 36), Gravity.START | Gravity.TOP));
        close.setOnClickListener(v -> {
            try {
                prefs().edit().putBoolean(key, true).apply();
                Mailbox.markRead(letterId());
            } catch (Throwable ignored) {
            }
            card.animate().alpha(0f).translationY(-dp(a, 8)).setDuration(180).withEndAction(() -> {
                ViewGroup parent = (ViewGroup) card.getParent();
                if (parent != null) parent.removeView(card);
            }).start();
        });
        card.setOnClickListener(v -> postcard(a));
        card.setContentDescription(Text.pick("Письмо от Нарезанного", "Лист від Нарізаного", "A letter from Narezany"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(a, 16), dp(a, 4), dp(a, 16), dp(a, 12));
        card.setLayoutParams(lp);
        return card;
    }

    private static android.graphics.Typeface hand(Context c) {
        try {
            return android.graphics.Typeface.createFromAsset(c.getAssets(), "margyt/fonts/caveat.ttf");
        } catch (Throwable error) {
            return android.graphics.Typeface.SERIF;
        }
    }

    static void postcard(final Activity a) {
        Mailbox.markRead(letterId());
        Paper.show(a, said("when"), null, said("letter"), Text.pick("Нарезанный", "Нарізаний", "Narezany"), Text.pick("Потом", "Потім", "Later"), said("go"), () -> play(a));
    }
}
