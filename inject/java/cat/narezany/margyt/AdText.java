package cat.narezany.margyt;
// Из ttcuz (автор tremorttcuz), перенесено в MargyT с разрешения автора.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The text side of AdWords, free of Android: words in a text, and advertising stretches in WebVTT subtitles.
 *
 * Words come in two kinds. A strong one names the thing itself (a casino or a drop site, "казино", the person's own
 * words): one is enough. A weak one is common speech that advertising also uses ("промокод", "депозит", "бонус"):
 * it counts only next to another hit, so "use my promo code" in an ordinary video marks nothing. A word matches at
 * the start of a word ("промокоду" has "промокод"), never inside one; brand names in latin letters also match with
 * the spaces taken out ("GG_DROP", "gg drop").
 */
final class AdText {
    private AdText() {}

    /**
     * Lower case, ё as е, anything but letters, digits and ".+-" as one space. A plain loop: this runs for every post
     * of the feed, and regular expressions here (compiled again on every call) were most of the feed's time.
     */
    static String normal(String text) {
        if (text == null || text.isEmpty()) return "";
        String lower = text.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(lower.length());
        boolean space = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == 'ё') c = 'е';
            if (Character.isLetterOrDigit(c) || c == '.' || c == '+' || c == '-') { out.append(c); space = false; }
            else if (!space) { out.append(' '); space = true; }
        }
        return out.toString();
    }

    /** A word with everything about it worked out once (it used to be worked out, with regexes, for every post). */
    static final class Word {
        final String word, whole, start, key;
        final boolean latinShort, shortName, glueable;
        Word(String w) {
            word = w;
            whole = " " + w + " ";
            start = " " + w;
            key = w.replace(" ", "");
            boolean latin = !w.isEmpty(), lettersOnly = true, apart = false;
            for (int i = 0; i < w.length(); i++) {
                char c = w.charAt(i);
                boolean az = c >= 'a' && c <= 'z', digit = c >= '0' && c <= '9', mark = c == ' ' || c == '.' || c == '+' || c == '-';
                if (!(az || digit || mark)) latin = false;
                if (!az) lettersOnly = false;
                if (digit || mark) apart = true;
            }
            boolean plain = !w.isEmpty();
            for (int i = 0; i < w.length(); i++) { char c = w.charAt(i); if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))) plain = false; }
            latinShort = w.length() <= 5 && plain;
            int space = w.lastIndexOf(' ');
            shortName = w.length() <= 5 || w.length() - space - 1 <= 3;
            glueable = w.length() >= 4 && latin && (apart || (lettersOnly && w.length() >= 6));
        }
    }

    private static final java.util.Map<String[], Word[]> compiled = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The words of a list, prepared once per list (the lists are kept and replaced whole, never changed in place). */
    static Word[] prepared(String[] words) {
        Word[] known = compiled.get(words);
        if (known != null) return known;
        known = new Word[words.length];
        for (int i = 0; i < words.length; i++) known[i] = new Word(words[i]);
        compiled.put(words, known);
        return known;
    }

    /** {strong hits, weak hits} of the words in a text. */
    static int[] hits(String text, String[] strong, String[] weak) {
        String t = " " + normal(text) + " ", glued = t.replace(" ", "");
        int s = 0, w = 0;
        for (Word word : prepared(strong)) if (has(t, glued, word, true)) s++;
        for (Word word : prepared(weak)) if (has(t, glued, word, false)) w++;
        return new int[]{s, w};
    }

    private static boolean has(String t, String glued, Word w, boolean brand) {
        if (w.word.isEmpty()) return false;
        // short latin words only whole ("bet" is not "better", "code" is not "codec")
        if (w.latinShort) return t.contains(w.whole) || (brand && w.glueable && glued.contains(w.key));
        // a short name, or one ending in a short word ("пинко", "1вин", "мост бет"), only whole: "пинкод", "один винт"
        // and "мост бетонный" are not ads
        if (brand && w.shortName) return t.contains(w.whole) || (w.glueable && glued.contains(w.key));
        if (t.contains(w.start)) return true;
        // a brand in latin letters or digits, written apart or joined ("gg drop", "gg_drop", "ggdrop")
        // (names only: a common word glued into its neighbours would be found everywhere)
        return brand && w.glueable && glued.contains(w.key);
    }

    /** Whether a text is advertising: a strong word, or two different weak ones. */
    static boolean advertising(String text, String[] strong, String[] weak) {
        int[] h = hits(text, strong, weak);
        return h[0] > 0 || h[1] >= 2;
    }

    /** The first strong word in a text, or null (for the person's own checks). */
    static String match(String text, String[] words) {
        String t = " " + normal(text) + " ", glued = t.replace(" ", "");
        for (Word w : prepared(words)) if (has(t, glued, w, true)) return w.word;
        return null;
    }

    /**
     * WebVTT → advertising stretches in milliseconds, [start, end] pairs.
     *
     * The lines that hit are grouped while they follow one another within 12 s (one read-out says the name, the
     * code and the bonus over several lines); a group counts if it has a strong word or two weak hits. The stretch
     * runs from the start of its first line to the end of its last, with a fraction of a second either side for
     * the subtitles being a little early or late -- not more, so the video around it is left alone.
     */
    static long[] stretches(String vtt, String[] own, String[] brands, boolean builtIn) {
        List<long[]> times = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        cues(vtt, times, texts);
        return stretches(times, texts, own, brands, builtIn);
    }

    /** The lines of WebVTT: {start, end} in milliseconds and the words, markup taken out. */
    static void cues(String vtt, List<long[]> times, List<String> texts) {
        String[] lines = vtt.replace("\r", "").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int arrow = line.indexOf("-->");
            if (arrow < 0) continue;
            long from = time(line.substring(0, arrow)), to = time(line.substring(arrow + 3));
            StringBuilder text = new StringBuilder();
            for (int j = i + 1; j < lines.length && !lines[j].trim().isEmpty() && !lines[j].contains("-->"); j++) text.append(lines[j]).append(' ');
            if (from < 0 || to <= from) continue;
            times.add(new long[]{from, to});
            texts.add(text.toString().replaceAll("<[^>]*>", " "));
        }
    }

    static final String[] SAID = {"рекламная пауза", "рекламная интеграция", "на правах рекламы", "рекламодател", "erid",
            "спонсор этого видео", "спонсор этого выпуска", "спонсор этого ролика", "спонсор выпуска", "спонсор ролика", "спонсор видео",
            "партнер этого видео", "партнер этого выпуска", "партнер выпуска", "реклама в этом видео", "sponsored by", "video is sponsored",
            "today's sponsor", "today s sponsor", "thanks to our sponsor", "sponsor of this video", "brought to you by", "paid partnership"};
    static final String[] CODE = {"промокод", "промо код", "promo code", "promocode", "use code", "use my code", "discount code", "with code", "with my code"};
    static final String[] CALL = {"ссылка в профиле", "ссылка в шапке", "ссылка в описании", "ссылка в закреп", "ссылка внизу", "ссылка под видео",
            "ссылку в профиле", "ссылку в шапке", "ссылку в описании", "ссылку оставл", "ссылку прикреп", "ссылочка в", "по моей ссылке",
            "по ссылке", "по реферальн", "регистрируйся", "регистрируйтесь", "зарегистрируйся", "зарегистрируйтесь", "скачивай по", "скачивайте по",
            "link in bio", "link in my bio", "link below", "link in the description", "link in description", "my link", "sign up", "referral"};
    static final String[] TOPIC = {"казино", "игровые автоматы", "игровых автомат", "фриспин", "бездеп", "вейджер", "отыгрыш", "первый депозит",
            "первого депозита", "первый деп", "букмекер", "ставки на спорт", "ставках на спорт", "открытие кейсов", "открываю кейсы", "открывай кейсы",
            "дропшиппинг", "депозит", "бонус", "ставк", "слоты", "слотах", "джекпот", "авиатор", "кейс", "скины", "голда", "вывод денег", "вывод средств",
            "пассивный доход", "арбитраж", "кэшбэк", "кешбэк", "скидк", "заработ", "розыгрыш",
            "casino", "slot machine", "free spins", "no deposit", "first deposit", "wager", "sportsbook", "sports betting", "gambling site", "case opening",
            "dropshipping", "deposit", "bonus", "jackpot", "slots", "aviator", "betting", "withdraw", "cashback", "skins", "cases", "giveaway", "discount"};

    static final class Hit {
        int said, own, brand, misheard;
        final java.util.BitSet code = new java.util.BitSet(), call = new java.util.BitSet(), topic = new java.util.BitSet();

        boolean any() { return said + own + brand + misheard > 0 || !code.isEmpty() || !call.isEmpty() || !topic.isEmpty(); }

        boolean hard() { return said + own + brand > 0 || !code.isEmpty() || !call.isEmpty(); }

        void add(Hit one) {
            said += one.said;
            own += one.own;
            brand += one.brand;
            misheard += one.misheard;
            code.or(one.code);
            call.or(one.call);
            topic.or(one.topic);
        }

        boolean advert() {
            if (said > 0 || own > 0) return true;
            boolean asks = !code.isEmpty() || !call.isEmpty();
            if (brand > 0) return asks || brand > 1 || !topic.isEmpty();
            if (misheard > 0) return asks && (!topic.isEmpty() || !code.isEmpty());
            if (!code.isEmpty()) return !call.isEmpty() || !topic.isEmpty();
            return !call.isEmpty() && topic.cardinality() > 0;
        }
    }

    private static void mark(java.util.BitSet into, String t, String glued, String[] words) {
        Word[] known = prepared(words);
        for (int i = 0; i < known.length; i++) if (has(t, glued, known[i], false)) into.set(i);
    }

    private static int count(String t, String glued, String[] words, boolean brand) {
        int found = 0;
        for (Word word : prepared(words)) if (has(t, glued, word, brand)) found++;
        return found;
    }

    static Hit scan(String text, String[] own, String[] brands, boolean builtIn) {
        Hit h = new Hit();
        String t = " " + normal(text) + " ", glued = t.replace(" ", "");
        h.own = count(t, glued, own, true);
        if (!builtIn) return h;
        h.said = count(t, glued, SAID, false);
        h.brand = count(t, glued, brands, true) > 0 ? 1 : 0;
        if (h.brand == 0 && near(t, brands)) h.misheard = 1;
        mark(h.code, t, glued, CODE);
        mark(h.call, t, glued, CALL);
        mark(h.topic, t, glued, TOPIC);
        return h;
    }

    // ------------------------------------------------------------------ names misheard

    static boolean near(String line, String[] brands) {
        String[] tokens = line.trim().split(" ");
        if (tokens.length == 0 || tokens[0].isEmpty()) return false;
        String[] keys = folded(brands);
        for (int i = 0; i < tokens.length; i++) {
            StringBuilder run = new StringBuilder();
            for (int j = 0; j < 2 && i + j < tokens.length; j++) {
                run.append(tokens[i + j]);
                String said = fold(run.toString());
                for (int k = 0; k < keys.length; k++) {
                    String key = keys[k];
                    if (key == null || j == 1 && brands[k].indexOf(' ') < 0) continue;
                    int limit = key.length() >= 10 ? 2 : 1;
                    if (Math.abs(said.length() - key.length()) > limit || said.length() < 2 || !key.startsWith(said.substring(0, 2))) continue;
                    if (distance(said, key, limit) <= limit) return true;
                }
            }
        }
        return false;
    }

    private static final java.util.Map<String[], String[]> folds = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static String[] folded(String[] words) {
        String[] known = folds.get(words);
        if (known != null) return known;
        known = new String[words.length];
        for (int i = 0; i < words.length; i++) { String f = fold(normal(words[i])); known[i] = f.length() >= 7 ? f : null; }
        folds.put(words, known);
        return known;
    }

    /** Letters folded by sound, Cyrillic and Latin alike, doubled letters made one, everything else taken out. */
    static String fold(String text) {
        StringBuilder out = new StringBuilder(text.length() + 4);
        for (int i = 0; i < text.length(); i++) {
            String sound = sound(text.charAt(i));
            for (int k = 0; k < sound.length(); k++) {
                char c = sound.charAt(k);
                if (out.length() == 0 || out.charAt(out.length() - 1) != c) out.append(c);
            }
        }
        return out.toString();
    }

    private static String sound(char c) {
        switch (c) {
            case 'а': return "a"; case 'б': return "b"; case 'в': case 'w': return "v"; case 'г': return "g"; case 'д': return "d";
            case 'е': case 'э': return "e"; case 'ж': return "zh"; case 'з': case 'z': case 'с': case 's': return "s";
            case 'и': case 'й': case 'ы': case 'y': case 'j': case 'i': return "i"; case 'к': case 'c': case 'q': case 'k': return "k";
            case 'л': return "l"; case 'м': return "m"; case 'н': return "n"; case 'о': return "o"; case 'п': return "p"; case 'р': return "r";
            case 'т': return "t"; case 'у': return "u"; case 'ф': return "f"; case 'х': case 'x': case 'h': return "h"; case 'ц': return "ts";
            case 'ч': return "ch"; case 'ш': case 'щ': return "sh"; case 'ю': return "iu"; case 'я': return "ia"; case 'ь': case 'ъ': return "";
            default:
                if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) return String.valueOf(c);
                return "";
        }
    }

    /** Edit distance with swapped neighbours as one edit; stops early past the limit (then returns limit + 1). */
    static int distance(String a, String b, int limit) {
        int n = a.length(), m = b.length();
        if (Math.abs(n - m) > limit) return limit + 1;
        int[] two = new int[m + 1], one = new int[m + 1], row = new int[m + 1];
        for (int j = 0; j <= m; j++) one[j] = j;
        for (int i = 1; i <= n; i++) {
            row[0] = i;
            int best = row[0];
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(one[j] + 1, row[j - 1] + 1), one[j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) v = Math.min(v, two[j - 2] + 1);
                row[j] = v;
                best = Math.min(best, v);
            }
            if (best > limit) return limit + 1;
            int[] t = two; two = one; one = row; row = t;
        }
        return one[m];
    }

    private static final long LOOSE = 5000L;

    private static long[] span(List<long[]> cues) {
        int first = 0, last = cues.size() - 1;
        while (first < last && cues.get(first)[2] == 0) first++;
        while (last > first && cues.get(last)[2] == 0) last--;
        while (first > 0 && cues.get(first)[0] - cues.get(first - 1)[1] <= LOOSE) first--;
        while (last < cues.size() - 1 && cues.get(last + 1)[0] - cues.get(last)[1] <= LOOSE) last++;
        long end = 0;
        for (int i = first; i <= last; i++) end = Math.max(end, cues.get(i)[1]);
        return new long[]{Math.max(0, cues.get(first)[0] - 300), end + 1500};
    }

    static long[] stretches(List<long[]> times, List<String> texts, String[] own, String[] brands, boolean builtIn) {
        List<List<long[]>> groups = new ArrayList<>();
        List<Hit> hits = new ArrayList<>();
        long reached = 0;
        for (int i = 0; i < times.size(); i++) {
            String self = texts.get(i);
            Hit h = scan(self, own, brands, builtIn);
            long start = times.get(i)[0], end = times.get(i)[1];
            if (i + 1 < times.size() && times.get(i + 1)[0] - end < 1500) {
                Hit next = scan(texts.get(i + 1), own, brands, builtIn), across = scan(lastWords(self) + " " + firstWords(texts.get(i + 1)), own, brands, builtIn);
                if (h.said + next.said == 0 && across.said > 0) { h.said = 1; end = times.get(i + 1)[1]; }
                if (h.own + next.own == 0 && across.own > 0) { h.own = 1; end = times.get(i + 1)[1]; }
                if (h.brand + next.brand == 0 && across.brand > 0) { h.brand = 1; end = times.get(i + 1)[1]; }
                across.code.andNot(next.code);
                across.call.andNot(next.call);
                h.code.or(across.code);
                h.call.or(across.call);
            }
            if (!h.any()) continue;
            if (groups.isEmpty() || start - reached > 12000) {
                groups.add(new ArrayList<>());
                hits.add(new Hit());
            }
            groups.get(groups.size() - 1).add(new long[]{start, end, h.hard() ? 1 : 0});
            hits.get(hits.size() - 1).add(h);
            reached = Math.max(reached, end);
        }
        List<long[]> kept = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) if (hits.get(i).advert()) kept.add(span(groups.get(i)));
        List<long[]> merged = new ArrayList<>();
        for (long[] k : kept) {
            long[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && k[0] <= last[1]) last[1] = Math.max(last[1], k[1]); else merged.add(k);
        }
        long[] out = new long[Math.min(merged.size(), 16) * 2];
        for (int i = 0; i < out.length / 2; i++) { out[2 * i] = merged.get(i)[0]; out[2 * i + 1] = merged.get(i)[1]; }
        return out;
    }

    private static String lastWords(String text) { String[] w = normal(text).trim().split(" "); return w.length < 2 ? w[w.length - 1] : w[w.length - 2] + " " + w[w.length - 1]; }
    private static String firstWords(String text) { String[] w = normal(text).trim().split(" "); return w.length < 2 ? w[0] : w[0] + " " + w[1]; }

    /** "00:01:02.500" or "01:02.500" → milliseconds; -1 when it is not a time. */
    static long time(String text) {
        String t = text.trim().split("\\s")[0].replace(',', '.');
        String[] parts = t.split(":");
        try {
            double seconds = Double.parseDouble(parts[parts.length - 1]);
            long minutes = parts.length > 1 ? Long.parseLong(parts[parts.length - 2]) : 0, hours = parts.length > 2 ? Long.parseLong(parts[parts.length - 3]) : 0;
            return Math.round(((hours * 60 + minutes) * 60 + seconds) * 1000);
        } catch (Throwable e) {
            return -1;
        }
    }
}
