import hashlib
import os
import re
import struct
import sys
import tempfile
import unittest

from test_calm_runtime import HOME, MOD, run

sys.path.insert(0, HOME)
from margyt import dexpatch

FORMS = ("zero", "one", "two", "few", "many", "other")

RULES = """package android.icu.text; import java.util.Locale;
public class PluralRules { public static PluralRules forLocale(Locale l) { return new PluralRules(); }
 public String select(double n) { int a = (int) n % 100, b = a % 10; return b == 1 && a != 11 ? "one" : b > 1 && b < 5 && (a < 10 || a > 20) ? "few" : "many"; } }"""

MAIN = """package cat.narezany.margyt;
import java.nio.*; import java.util.*; import java.util.regex.*;
public class Run {
    static CharSequence styled(String words) { return "<" + words + ">"; }
%s
    public static void main(String[] args) throws Exception {
        byte[] raw = Base64.getDecoder().decode("%s");
        Book book = new Book(raw, new Locale("ru"));
        System.out.println("plain " + book.text(0x7F110001) + "|" + book.text(0x7F110005) + "|" + book.text(0x7F110003) + "|" + book.text(0x7F1100FF) + "|" + book.text(0x7F0A0001));
        System.out.println("same " + (book.text(0x7F110001) == book.text(0x7F110001)));
        System.out.println("styled " + book.text(0x7F110004));
        System.out.println("plural " + book.plural(0x7F100002, 1) + "|" + book.plural(0x7F100002, 3) + "|" + book.plural(0x7F100002, 11) + "|" + book.plural(0x7F100009, 1));
        System.out.println("no_many " + book.plural(0x7F100003, 7));
        String[] junk = {"", "TUxORw==", "AAAAAAAAAAAAAAAAAAAA"};
        int refused = 0;
        for (String one : junk) try { new Book(Base64.getDecoder().decode(one), null); } catch (RuntimeException e) { refused++; }
        System.out.println("junk " + refused);
        String[] every = {"ru", "en", "es", "es-419", "pt", "pt-BR", "zh", "zh-TW", "he", "id", "fr", "fr-CA", "nb", "fil"};
        StringBuilder got = new StringBuilder();
        for (String tag : "ru-RU en-GB es-ES es-MX pt-BR pt-PT zh-Hant-TW zh-CN iw-IL in fr-CA no tl de".split(" ")) got.append(match(every, tag)).append(',');
        System.out.println("match " + got);
        System.out.println("other " + "[" + match(new String[]{"en"}, "ru-RU") + "]");
        System.out.println("slug " + slug(" cat.vasya.kotiki ") + "|" + slug("https://id.narez.xyz/?get=cat.vasya.kotiki&x=1") + "|" + slug("kotiki") + "|" + slug("cat.vasya.a b"));
        System.out.println("own " + book.own);
        Map<String, String> apart = apart(book.own);
        System.out.println("apart " + new HashSet<>(apart.values()).size() + "," + apart.get("Лента").equals(apart.get("Лента")) + "," + apart.get("Лента").equals("Видео") + "," + apart.get("Лента").startsWith("Видео"));
        System.out.println("stored " + after("<string name='key_current_locale'>ru-RU</string>") + "|" + after("x key_current_locale#en##key_current_locale#zh-Hant-TW#") + "|" + after("pref_language_key") + "|" + after("key_current_locale###"));
        System.out.println("parse " + parse("ru-RU") + "," + parse("uk") + "," + parse("zh-Hant-TW") + "," + parse("zh_CN") + "," + parse("es_419"));
        System.out.println("key " + key("Версия: "));
        Words words = new Words();
        words.add(1, false, "Комментарии");
        words.add(2, false, "%%1$s и ещё %%2$s");
        words.add(3, false, "Ответ для {username}");
        words.add(4, true, "%%1$s просмотр");
        words.add(5, false, "%%d%%%% готово");
        words.add(6, false, "%%s");
        words.add(7, false, "Ответ для {username} и друзей");
        for (String shown : new String[]{"  комментарии ", "Вася и ещё 12", "Ответ для Пети", "Ответ для Пети и друзей", "5 просмотр", "40%% готово", "Привет, как дела?", ""}) {
            Line line = words.find(shown);
            System.out.println("find" + (n++) + " " + (line == null ? "-" : line.id + (line.many ? "many" : "") + (line.exact ? "exact" : "")));
        }
    }
    static int n;
}
"""


def cut(text, start, end):
    at = text.index(start)
    return text[at:text.index(end, at)]


def binary(strings, plurals, own=None):
    body, ids, offs, qids, qoffs = b"", [], [], [], []
    for rid, (kind, text) in sorted(strings.items()):
        ids.append(rid)
        offs.append(len(body))
        body += struct.pack(">BI", kind, len(text.encode())) + text.encode()
    for rid, forms in sorted(plurals.items()):
        qids.append(rid)
        qoffs.append(len(body))
        body += bytes([len(forms)]) + b"".join(struct.pack(">BI", FORMS.index(f), len(t.encode())) + t.encode() for f, t in forms.items())
    pack = lambda values: struct.pack(">%dI" % len(values), *values)
    main = struct.pack(">4sBII", b"MLNG", 1, len(ids), len(qids)) + pack(ids) + pack(offs) + pack(qids) + pack(qoffs) + body
    if not own:
        return main
    tail = b"".join(struct.pack(">I", len(p.encode())) + p.encode() for pair in own.items() for p in pair)
    return main + tail + struct.pack(">II4s", len(main), len(own), b"MOWN")


class TongueTest(unittest.TestCase):
    def test_book_words_and_locales(self):
        import base64
        with open(os.path.join(MOD, "Tongue.java"), encoding="utf-8") as handle:
            tongue = handle.read()
        with open(os.path.join(MOD, "TongueDesk.java"), encoding="utf-8") as handle:
            desk = handle.read()
        with open(os.path.join(MOD, "Voice.java"), encoding="utf-8") as handle:
            voice = handle.read()
        parts = "\n".join((
            "static final int STRINGS = 0x7F110000;",
            cut(tongue, "    private static final String[] FORMS", "\n"),
            cut(tongue, "    static final class Book {", "    private static final class Turn"),
            cut(tongue, "    static String match(String[] codes, String tag)", "    static String spoken"),
            cut(tongue, "    static String slug(String typed)", "    static void find("),
            cut(voice, "    private static final String SEEN", "    private static volatile Locale chosen"),
            cut(voice, "    static Locale parse(", "    private static String stored"),
            cut(voice, "    static String after(", "    static void hear("),
            cut(voice, "    static Map<String, String> apart", "    static String source("),
            voice[voice.index("    static String key("):voice.rindex("}")],
            cut(desk, "    private static final Pattern PLACE", "\n"),
            cut(desk, "    static final class Line {", "    private static volatile Words words"),
        )).replace("Build.VERSION.SDK_INT", "30")
        raw = binary({0x7F110001: (0, "Мяу"), 0x7F110004: (1, "Открой <b>меню</b>"), 0x7F110005: (0, "Гав %1$s")},
                     {0x7F100002: {"one": "%d мур", "few": "%d мура", "many": "%d муров", "other": "%d мурчаний"}, 0x7F100003: {"one": "a", "other": "b"}},
                     {"Лента": "Видео", "Профиль": "Видео", "Версия: ": "Лапка: "})
        got = run({"android/icu/text/PluralRules.java": RULES, "cat/narezany/margyt/Run.java": MAIN % (parts, base64.b64encode(raw).decode())}, "Run")
        self.assertEqual("Мяу|Гав %1$s|null|null|null", got["plain"])
        self.assertEqual("true", got["same"])
        self.assertEqual("<Открой <b>меню</b>>", got["styled"])
        self.assertEqual("%d мур|%d мура|%d муров|null", got["plural"])
        self.assertEqual("b", got["no_many"])
        self.assertEqual("3", got["junk"])
        self.assertEqual("ru,en,es,es-419,pt-BR,pt,zh-TW,zh,he,id,fr-CA,nb,fil,,", got["match"])
        self.assertEqual("[]", got["other"])
        self.assertEqual("{Лента=Видео, Профиль=Видео, Версия: =Лапка: }", got["own"])
        self.assertEqual("3,true,false,true", got["apart"])
        self.assertEqual("ru-RU|zh-Hant-TW||", got["stored"])
        self.assertEqual("ru_RU,uk,zh_TW,zh_CN,es_419", got["parse"])
        self.assertEqual(hashlib.sha1("m\0Версия: ".encode()).hexdigest()[:12], got["key"])
        self.assertEqual("cat.vasya.kotiki|cat.vasya.kotiki||", got["slug"])
        self.assertEqual(["1exact", "2", "3", "7", "4many", "5", "-", "-"], [got["find%d" % i] for i in range(8)])

    def test_every_text_request_asks_the_language_first(self):
        smali = (".class public LX/07q0;\n.super Landroid/content/res/Resources;\n\n"
                 ".field public LIZIZ:Ljava/util/Locale;\n\n"
                 + "".join(".method public final %s\n    .registers 9\n\n    .prologue\n    const/4 v0, 0x0\n\n    return-object v0\n.end method\n\n" % one
                           for one in ("getText(I)Ljava/lang/CharSequence;", "getText(ILjava/lang/CharSequence;)Ljava/lang/CharSequence;",
                                       "getQuantityText(II)Ljava/lang/CharSequence;", "getTextArray(I)[Ljava/lang/CharSequence;")))
        with tempfile.TemporaryDirectory() as root:
            os.makedirs(os.path.join(root, "X"))
            path = os.path.join(root, "X", "07q0.smali")
            with open(path, "w", encoding="utf-8") as handle:
                handle.write(smali)
            self.assertEqual({"own language text": 3}, dexpatch.rewrite_births(root))
            with open(path, encoding="utf-8") as handle:
                made = handle.read()
        self.assertEqual(2, made.count("Tongue;->text(Ljava/util/Locale;I)"))
        self.assertEqual(1, made.count("Tongue;->plural(Ljava/util/Locale;II)"))
        for method in re.findall(r"(?s)\.method.*?\.end method", made):
            if "Tongue;" in method:
                self.assertLess(method.index("Tongue;"), method.index("const/4 v0"))

    def test_new_words_are_translated(self):
        with open(os.path.join(MOD, "Local.java"), encoding="utf-8") as handle:
            known = handle.read()
        said = set()
        for name in os.listdir(MOD):
            if name.endswith(".java"):
                with open(os.path.join(MOD, name), encoding="utf-8") as handle:
                    said |= set(re.findall(r'Local\.fixed\("([^"]+)"\)', handle.read()))
        self.assertGreater(len(said), 35)
        self.assertEqual([], sorted(one for one in said if 'add("%s"' % one not in known))

    def test_words_about_languages_are_never_given_away(self):
        sys.path.insert(0, os.path.join(HOME, "tools"))
        import ownwords
        rows, kept = ownwords.collect()
        given = {word for row in rows for word in row}
        self.assertGreater(len(rows), 1500)
        for word in ("Свои языки", "Режим переводчика", "Добавить язык", "Портал переводчиков", "Custom languages", "Власні мови"):
            self.assertNotIn(word, given)
        self.assertIn("Свои языки", kept)
        for name in ("Tongue.java", "TongueDesk.java"):
            with open(os.path.join(MOD, name), encoding="utf-8") as handle:
                text = handle.read()
            self.assertNotIn("Local.of(", text)
            self.assertIsNone(re.search(r"\bText\.[A-Z_]{3,}", text))
        with open(os.path.join(MOD, "SettingsActivity.java"), encoding="utf-8") as handle:
            page = cut(handle.read(), "private static List<TongueDesk.Desk> tongueDesks;", "private static final class RoundPicture")
        self.assertNotIn("Local.of(", page)
        self.assertIsNone(re.search(r"\bText\.[A-Z_]{3,}", page))

    def test_nothing_asks_the_phone_for_the_language(self):
        for name in sorted(os.listdir(MOD)):
            if name.endswith(".java") and name != "Voice.java":
                with open(os.path.join(MOD, name), encoding="utf-8") as handle:
                    self.assertNotIn("Locale.getDefault().getLanguage()", handle.read(), name)


if __name__ == "__main__":
    unittest.main()
