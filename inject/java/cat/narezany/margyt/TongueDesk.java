package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class TongueDesk {
    private TongueDesk() {}

    static final String ON = "tongue_desk", PACK = "tongue_desk_pack";
    private static final int PLURALS = 0x7F100000;
    private static final int[] AMOUNTS = {1, 2, 5, 0};
    private static final Pattern PLACE = Pattern.compile("%(?:\\d+\\$)?[-#+0,]*\\d*(?:\\.\\d+)?[a-zA-Z@]|\\{\\{[^{}]{1,60}\\}\\}|\\{[^{},]{1,60}\\}|\\[[A-Za-z]+(?:_[A-Za-z]+)+\\]|%%");
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    interface Teams { void done(boolean linked, List<Desk> desks, String trouble); }

    static final class Desk {
        int id;
        String slug = "", name = "";
        String[] codes = {}, names = {};

        static Desk of(JSONObject from) {
            Tongue.Pack pack = Tongue.Pack.of(from);
            Desk one = new Desk();
            one.id = from.optInt("id");
            one.slug = pack.slug;
            one.name = pack.name;
            one.codes = pack.codes;
            one.names = pack.names;
            return one;
        }

        JSONObject json() throws Exception {
            JSONArray list = new JSONArray();
            for (int i = 0; i < codes.length; i++) list.put(new JSONObject().put("code", codes[i]).put("ru", names[i]));
            return new JSONObject().put("id", id).put("slug", slug).put("name", name).put("targets", list);
        }
    }

    private static volatile Boolean on;
    private static volatile Desk desk;

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, 0);
    }

    static boolean on() {
        Boolean known = on;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null) return false;
        return on = prefs.getBoolean(ON, false) && desk() != null;
    }

    static Desk desk() {
        if (desk != null) return desk;
        SharedPreferences prefs = prefs();
        String kept = prefs == null ? "" : prefs.getString(PACK, "");
        if (kept.isEmpty()) return null;
        try {
            return desk = Desk.of(new JSONObject(kept));
        } catch (Exception error) {
            return null;
        }
    }

    static String[] codes() {
        Desk now = desk();
        return now == null ? new String[0] : now.codes;
    }

    static File draft(Context context, String code) {
        Desk now = desk();
        return new File(Tongue.folder(context), "draft-" + (now == null ? 0 : now.id) + "-" + Version.TIKTOK + "-" + code + ".bin");
    }

    private static Net.Said talk(JSONObject body) throws Exception {
        String uid = Account.id(), token = Mine.token();
        if (uid == null || uid.isEmpty() || token.isEmpty()) return new Net.Said(403, "{\"error\":\"prove\"}");
        return Net.talk(Badges.SERVER + "/margyid/lang", body.put("uid", uid).put("token", token).put("base", Version.TIKTOK).toString());
    }


    static String trouble(Net.Said said) {
        try {
            String why = new JSONObject(said.body).optString("error", "");
            if (Mine.PROVE.equals(why)) return why;
            if (!why.isEmpty()) return why;
        } catch (Exception ignored) {
        }
        return Local.fixed("Нет связи с порталом переводчиков. Попробуй позже.");
    }

    static void mine(final Teams then) {
        Net.away("my languages", () -> {
            boolean linked = false;
            List<Desk> out = new ArrayList<>();
            String why = null;
            try {
                Net.Said said = talk(new JSONObject().put("do", "mine"));
                if (said.ok()) {
                    JSONObject body = new JSONObject(said.body);
                    linked = body.optBoolean("linked");
                    JSONArray list = body.optJSONArray("packs");
                    for (int i = 0; list != null && i < list.length(); i++) out.add(Desk.of(list.getJSONObject(i)));
                } else why = trouble(said);
            } catch (Throwable error) {
                Diary.note("my languages: " + error);
                why = Local.fixed("Нет связи с порталом переводчиков. Попробуй позже.");
            }
            final boolean known = linked;
            final String trouble = why;
            MAIN.post(() -> then.done(known, out, trouble));
        });
    }

    static void check() {
        if (!on()) return;
        mine((linked, desks, trouble) -> {
            if (trouble != null || desk() == null) return;
            for (final Desk one : desks) if (one.id == desk().id) {
                keep(one, true);
                final Context context = Margy.context();
                final String code = Tongue.match(one.codes, Tongue.theirs());
                if (context != null && !code.isEmpty()) Net.away("language draft", () -> pull(context, one, code));
                return;
            }
            stop();
            Screen.say(Local.fixed("Ты больше не в команде языка, режим переводчика выключен."));
        });
    }

    private static void keep(Desk one, boolean state) {
        SharedPreferences prefs = prefs();
        if (prefs == null) return;
        try {
            prefs.edit().putString(PACK, one.json().toString()).putBoolean(ON, state).apply();
        } catch (Exception error) {
            Diary.note("desk: " + error);
        }
        desk = one;
        on = state;
    }

    static void stop() {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(ON, false).apply();
        on = false;
        words = null;
        Tongue.fresh = null;
        Tongue.again();
    }

    private static String pull(Context context, Desk one, String code) {
        try {
            Net.Said said = talk(new JSONObject().put("do", "draft").put("id", one.id).put("target", code));
            if (!said.ok()) return trouble(said);
            byte[] raw = Tongue.unzip(Base64.decode(new JSONObject(said.body).getString("data"), Base64.DEFAULT));
            new Tongue.Book(raw, null);
            File into = new File(Tongue.folder(context), "draft-" + one.id + "-" + Version.TIKTOK + "-" + code + ".bin");
            return Net.save(into, raw) ? null : Local.fixed("Не получилось скачать язык. Попробуй позже.");
        } catch (Throwable error) {
            Diary.note("language draft: " + error);
            return Local.fixed("Не получилось скачать язык. Попробуй позже.");
        }
    }

    static void begin(final Desk one, final Tongue.Said then) {
        final Context context = Margy.context();
        final Locale locale = Tongue.theirs();
        final String code = Tongue.match(one.codes, locale);
        if (code.isEmpty()) {
            then.done(Local.fixed("Этот язык сделан для другого языка TikTok."));
            return;
        }
        Net.away("language draft", () -> {
            final String trouble = pull(context, one, code);
            MAIN.post(() -> {
                if (trouble == null) {
                    keep(one, true);
                    Tongue.fresh = new HashMap<>();
                    Tongue.again();
                    learn();
                }
                then.done(trouble);
            });
        });
    }

    static final class Line {
        final int id;
        final boolean many, exact;
        String own = "";
        Line(int id, boolean many, boolean exact) { this.id = id; this.many = many; this.exact = exact; }
    }

    private static final class Shape {
        final int id;
        final boolean many;
        final String core, words;
        final int weight;
        Pattern pattern;
        Shape(int id, boolean many, String core, String words) {
            this.id = id;
            this.many = many;
            this.core = core;
            this.words = words;
            weight = tidy(PLACE.matcher(words).replaceAll(" ")).length();
        }
    }

    static final class Words {
        final HashMap<String, Integer> plain = new HashMap<>();
        final List<Shape> shapes = new ArrayList<>();

        void add(int id, boolean many, CharSequence said) {
            String text = said == null ? "" : said.toString();
            if (text.trim().isEmpty()) return;
            Matcher found = PLACE.matcher(text);
            if (!found.find()) {
                if (!many && !plain.containsKey(tidy(text))) plain.put(tidy(text), id);
                else if (many) shapes.add(new Shape(id, true, tidy(text), text));
                return;
            }
            String core = "";
            int at = 0;
            found.reset();
            while (found.find()) {
                String part = text.substring(at, found.start());
                if (part.trim().length() > core.trim().length()) core = part;
                at = found.end();
            }
            if (text.substring(at).trim().length() > core.trim().length()) core = text.substring(at);
            if (core.trim().length() >= 2) shapes.add(new Shape(id, many, tidy(core), text));
        }

        Line find(String shown) {
            String text = tidy(shown);
            if (text.isEmpty()) return null;
            Integer exact = plain.get(text);
            if (exact != null) return new Line(exact, false, true);
            Shape best = null;
            for (Shape one : shapes) {
                if (best != null && one.weight <= best.weight || !text.contains(one.core)) continue;
                if (one.pattern == null) one.pattern = pattern(one.words);
                if (one.pattern.matcher(text).matches()) best = one;
            }
            return best == null ? null : new Line(best.id, best.many, false);
        }

        static Pattern pattern(String words) {
            StringBuilder out = new StringBuilder();
            Matcher found = PLACE.matcher(words);
            int at = 0;
            while (found.find()) {
                out.append(quoted(words.substring(at, found.start()))).append(found.group().equals("%%") ? "%" : "(.{0,160}?)");
                at = found.end();
            }
            return Pattern.compile(out.append(quoted(words.substring(at))).toString(), Pattern.DOTALL);
        }

        private static String quoted(String part) {
            String head = part.isEmpty() || !Character.isWhitespace(part.charAt(0)) ? "" : "\\s*";
            String tail = part.isEmpty() || !Character.isWhitespace(part.charAt(part.length() - 1)) ? "" : "\\s*";
            String core = tidy(part);
            return core.isEmpty() ? part.isEmpty() ? "" : "\\s*" : head + Pattern.quote(core) + tail;
        }
    }

    static String tidy(CharSequence text) {
        return text.toString().replace(' ', ' ').replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069]", "")
                .replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    private static volatile Words words;
    private static volatile boolean learning;

    static void learn() {
        final Context context = Margy.context();
        if (context == null || words != null || learning) return;
        learning = true;
        Net.away("language words", () -> {
            try {
                Resources from = theirs(context);
                Words made = new Words();
                read(from, made, false);
                read(from, made, true);
                words = made;
                Diary.note("language words: " + made.plain.size() + " + " + made.shapes.size());
            } catch (Throwable error) {
                Diary.note("language words: " + error);
            } finally {
                learning = false;
                Tongue.plain = null;
            }
        });
    }

    private static Resources theirs(Context context) {
        Activity screen = Screen.now();
        Context from = screen == null || screen.getClass().getName().startsWith("cat.narezany.") ? context : screen;
        try {
            Object made = Class.forName("com.ss.android.ugc.aweme.nxreword.manager.NxRewordManager")
                    .getMethod("LJFF", Context.class, Resources.class).invoke(null, from, from.getResources());
            if (made instanceof Resources) return (Resources) made;
        } catch (Throwable error) {
            Diary.detail("language words: " + error);
        }
        return from.getResources();
    }

    private static void read(Resources from, Words into, boolean original) {
        Tongue.plain = original ? Thread.currentThread() : null;
        int misses = 0;
        for (int i = 0; i < 0x10000 && misses < 64; i++) {
            if (!known(from, Tongue.STRINGS + i)) { misses++; continue; }
            misses = 0;
            try { into.add(Tongue.STRINGS + i, false, from.getText(Tongue.STRINGS + i)); } catch (RuntimeException ignored) { }
        }
        misses = 0;
        for (int i = 0; i < 0x10000 && misses < 64; i++) {
            if (!known(from, PLURALS + i)) { misses++; continue; }
            misses = 0;
            String last = "";
            for (int amount : AMOUNTS) {
                try {
                    String said = from.getQuantityText(PLURALS + i, amount).toString();
                    if (!said.equals(last)) into.add(PLURALS + i, true, last = said);
                } catch (RuntimeException ignored) { }
            }
        }
        Tongue.plain = null;
    }

    private static boolean known(Resources from, int id) {
        try {
            return from.getResourceTypeName(id) != null;
        } catch (RuntimeException missing) {
            return false;
        }
    }

    private static float downX, downY;
    private static boolean waiting, taken;
    private static Runnable hold;

    static boolean touch(final Window window, MotionEvent event) {
        if (!on() || window == null) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                drop();
                taken = false;
                downX = event.getRawX();
                downY = event.getRawY();
                waiting = true;
                hold = () -> held(window);
                MAIN.postDelayed(hold, Math.max(280, ViewConfiguration.getLongPressTimeout() - 60));
                return false;
            case MotionEvent.ACTION_MOVE:
                float slop = ViewConfiguration.get(window.getContext()).getScaledTouchSlop();
                if (waiting && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) > slop) drop();
                return taken;
            default:
                drop();
                return taken;
        }
    }

    private static void drop() {
        waiting = false;
        if (hold != null) MAIN.removeCallbacks(hold);
        hold = null;
    }

    private static void held(Window window) {
        if (!waiting) return;
        waiting = false;
        View root = window.getDecorView();
        boolean ours = activity(window.getContext()) != null && activity(window.getContext()).getClass().getName().startsWith("cat.narezany.");
        if (!ours && words == null) {
            learn();
            Screen.say(Local.fixed("Готовлю список строк, зажми ещё раз через пару секунд."));
            return;
        }
        List<TextView> under = new ArrayList<>();
        look(root, Math.round(downX), Math.round(downY), under, new int[2]);
        for (int i = under.size() - 1; i >= 0; i--) {
            TextView view = under.get(i);
            String shown = String.valueOf(view instanceof EditText ? view.getHint() : view.getText());
            Line line = ours ? own(shown) : words.find(shown);
            if (line == null) continue;
            taken = true;
            cancel(root);
            root.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            open(root.getContext(), view, line);
            return;
        }
    }

    private static Line own(String shown) {
        String source = Voice.source(shown);
        if (source.isEmpty()) return null;
        Line line = new Line(0, false, true);
        line.own = Voice.key(source);
        return line;
    }

    private static void cancel(View root) {
        long now = android.os.SystemClock.uptimeMillis();
        MotionEvent stop = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0);
        if (root instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) ((ViewGroup) root).getChildAt(i).dispatchTouchEvent(stop);
        stop.recycle();
    }

    private static void look(View view, int x, int y, List<TextView> into, int[] at) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() < .05f || view.getWidth() == 0) return;
        view.getLocationOnScreen(at);
        boolean inside = x >= at[0] && y >= at[1] && x < at[0] + view.getWidth() && y < at[1] + view.getHeight();
        if (inside && view instanceof TextView) into.add((TextView) view);
        if (!(view instanceof ViewGroup) || !inside && ((ViewGroup) view).getClipChildren()) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) look(((ViewGroup) view).getChildAt(i), x, y, into, at);
    }

    static void attach(Dialog dialog) {
        if (!on() || dialog == null || dialog.getClass().getName().startsWith("cat.narezany.")) return;
        final Window window = dialog.getWindow();
        final Window.Callback base = window == null ? null : window.getCallback();
        if (base == null) return;
        window.setCallback((Window.Callback) java.lang.reflect.Proxy.newProxyInstance(base.getClass().getClassLoader(), new Class<?>[]{Window.Callback.class}, (proxy, method, args) -> {
            if (args != null && args.length == 1 && args[0] instanceof MotionEvent && method.getName().equals("dispatchTouchEvent")
                    && touch(window, (MotionEvent) args[0])) return true;
            try {
                return method.invoke(base, args);
            } catch (java.lang.reflect.InvocationTargetException thrown) {
                throw thrown.getCause();
            }
        }));
    }

    private static Activity activity(Context context) {
        for (int i = 0; i < 10 && context instanceof ContextWrapper; i++) {
            if (context instanceof Activity) return (Activity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return Screen.now();
    }

    private static void open(Context context, final TextView view, final Line line) {
        final Activity screen = activity(context);
        if (screen == null) return;
        final Dialog wait = Popup.shown(screen, Local.fixed("Открываю строку…"));
        ask(line, null, (body, trouble) -> {
            try { if (wait != null && wait.isShowing()) wait.dismiss(); } catch (Throwable ignored) { }
            if (screen.isFinishing() || screen.isDestroyed()) return;
            if (body == null) { Screen.say(trouble); return; }
            sheet(screen, view, line, body);
        });
    }

    interface Reply { void done(JSONObject line, String trouble); }

    private static void ask(final Line line, final Object text, final Reply then) {
        final Desk now = desk();
        final String code = now == null ? "" : Tongue.match(now.codes, Tongue.theirs());
        Net.away("language line", () -> {
            JSONObject found = null;
            String why = Local.fixed("Нет связи с порталом переводчиков. Попробуй позже.");
            try {
                JSONObject body = new JSONObject().put("do", "line").put("id", now == null ? 0 : now.id).put("target", code);
                if (line.own.isEmpty()) body.put("rid", line.id); else body.put("key", line.own);
                if (text != null) body.put("text", text);
                Net.Said said = talk(body);
                if (said.ok()) found = new JSONObject(said.body).getJSONObject("line");
                else if (said.code == 404 && !line.own.isEmpty()) why = Local.fixed("Эту надпись менять нельзя.");
                else {
                    why = trouble(said);
                    if (Mine.PROVE.equals(why)) why = Local.fixed("Подтверди аккаунт TikTok в настройках MargyT.");
                }
            } catch (Throwable error) {
                Diary.note("language line: " + error);
            }
            final JSONObject got = found;
            final String trouble = why;
            MAIN.post(() -> then.done(got, trouble));
        });
    }

    private static void sheet(final Activity screen, final TextView view, final Line line, JSONObject body) {
        Skin skin = Skin.remembered(screen);
        final Panel panel = Panel.with(screen, skin, Local.fixed("Перевод"));
        final Map<String, EditText> fields = new LinkedHashMap<>();
        Object source = body.opt("source"), text = body.opt("text");
        if (source instanceof JSONObject) {
            for (Iterator<String> forms = ((JSONObject) source).keys(); forms.hasNext(); ) {
                String form = forms.next();
                panel.text(form(form) + ": " + ((JSONObject) source).optString(form));
                fields.put(form, field(panel, text instanceof JSONObject ? ((JSONObject) text).optString(form) : ""));
            }
        } else {
            String hint = body.optString("hint", "");
            panel.text(source + (hint.isEmpty() ? "" : "\n" + hint));
            fields.put("", field(panel, text instanceof String ? (String) text : ""));
        }
        JSONObject by = body.optJSONObject("by");
        if (by != null) panel.text(Local.fixed("Перевод: ") + by.optString("display_name"));
        panel.primaryKeepOpen(Local.fixed("Сохранить"), () -> {
            Object value;
            try {
                if (fields.containsKey("")) value = fields.get("").getText().toString();
                else {
                    JSONObject forms = new JSONObject();
                    for (Map.Entry<String, EditText> one : fields.entrySet()) forms.put(one.getKey(), one.getValue().getText().toString());
                    value = forms;
                }
            } catch (Exception error) {
                return;
            }
            panel.busy(true, Local.fixed("Сохраняю…"));
            ask(line, value, (saved, trouble) -> {
                panel.busy(false, saved == null ? trouble : null);
                if (saved == null) return;
                panel.close();
                saved(view, line, saved);
            });
        });
        panel.quiet(Local.fixed("Закрыть"), null);
        panel.show();
    }

    private static EditText field(Panel panel, String text) {
        EditText field = panel.field(Local.fixed("Твой вариант"));
        field.setSingleLine(false);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setMaxLines(6);
        field.setText(text);
        field.setSelection(field.length());
        return field;
    }

    private static String form(String form) {
        switch (form) {
            case "zero": return Local.fixed("Ноль");
            case "one": return Local.fixed("Один");
            case "two": return Local.fixed("Два");
            case "few": return Local.fixed("Несколько");
            case "many": return Local.fixed("Много");
            default: return Local.fixed("Остальные");
        }
    }

    private static void saved(TextView view, Line line, JSONObject body) {
        if (!line.own.isEmpty()) {
            view.setText(body.optString("text", body.optString("source")));
            SettingsActivity.restartOwed();
            Screen.say(Local.fixed("Сохранено. Везде сменится после перезапуска TikTok."));
            return;
        }
        if (line.many || !(body.opt("source") instanceof String)) {
            Screen.say(Local.fixed("Сохранено. Появится после перезапуска TikTok."));
            return;
        }
        String words = body.optString("text", "");
        CharSequence said = body.optInt("kind") == 1 && !words.isEmpty() ? Tongue.styled(words) : words;
        HashMap<Integer, CharSequence> edits = Tongue.fresh == null ? new HashMap<>() : new HashMap<>(Tongue.fresh);
        JSONArray ids = body.optJSONArray("ids");
        for (int i = 0; ids != null && i < ids.length(); i++) edits.put(ids.optInt(i), said);
        Tongue.fresh = edits;
        Words known = TongueDesk.words;
        if (known != null && !words.isEmpty()) known.add(line.id, false, said);
        if (line.exact) {
            CharSequence shown = words.isEmpty() ? body.optString("source") : said;
            if (view instanceof EditText) view.setHint(shown); else view.setText(shown);
        }
        Screen.say(Local.fixed("Сохранено"));
    }
}
