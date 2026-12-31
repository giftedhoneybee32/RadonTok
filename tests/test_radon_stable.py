"""Device-independent checks for Radon Dark, local profile data and the holiday calendar."""
import json
from pathlib import Path
import unittest

from margyt import axml, outline
from test_calm_runtime import MOD, run


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "assets" / "radontok"
PACKAGE = "cat/narezany/margyt/"


class RadonStable(unittest.TestCase):
    def test_outline_compiles_to_unique_stroked_vectors(self):
        with (ASSETS / "outline.txt").open(encoding="utf-8") as source:
            icons = list(outline.icons(source))
        self.assertEqual(len(icons), len(dict(icons)))
        self.assertEqual(len(icons), len(set(data for _, data in icons)))
        for name, data in icons:
            doc = axml.Axml.parse(data)
            self.assertEqual(len(doc.elements("vector")), 1, name)
            path, = doc.elements("path")
            self.assertTrue(doc.attr_string(path, "pathData").startswith("M"), name)
            self.assertEqual(doc.attr(path, "strokeWidth").data, 0x3fe00000, name)

    def test_locales_and_movable_holiday(self):
        events = json.loads((ASSETS / "holidays.json").read_text(encoding="utf-8"))
        self.assertEqual({e["id"] for e in events if e["locale"] == "ru"},
                         {"new_year", "feb23", "mar8", "may1", "may9", "june12", "sep1"})
        self.assertEqual({e["id"] for e in events if e["locale"] == "en"},
                         {"christmas", "valentines", "thanksgiving", "july4", "patrick", "halloween"})
        fields = ("id", "locale", "start", "end", "tint")
        rows = ", ".join("new JSONObject(%s)" % ", ".join(json.dumps(e[k]) for k in fields)
                         for e in events)
        files = {
            PACKAGE + "holiday/HolidayTheme.java": (Path(MOD) / "holiday/HolidayTheme.java").read_text(encoding="utf-8"),
            "org/json/JSONObject.java": """package org.json;
                public class JSONObject extends java.util.HashMap<String, String> {
                    public JSONObject(String id, String language, String start, String end, String tint) {
                        put("id", id); put("locale", language); put("start", start); put("end", end); put("tint", tint);
                    }
                    public String getString(String key) { return get(key); }
                    public String optString(String key, String fallback) { return getOrDefault(key, fallback); }
                }""",
            "android/graphics/Color.java": """package android.graphics;
                public class Color { public static int parseColor(String hex) {return Integer.parseInt(hex.substring(1),16);} }""",
            PACKAGE + "Run.java": """package cat.narezany.margyt;
                import org.json.JSONObject;
                import java.util.*;
                import cat.narezany.margyt.holiday.HolidayTheme;
                public class Run {
                    public static void main(String[] args) throws Exception {
                        for (JSONObject event : new JSONObject[]{%s}) {
                            HolidayTheme h = new HolidayTheme(event);
                            int count = 0;
                            Calendar d = new GregorianCalendar(2026, 0, 1);
                            for (; d.get(Calendar.YEAR) == 2026; d.add(Calendar.DATE, 1)) {
                                if (h.activeOn("ru".equals(h.locale) ? "en" : "ru", d)) throw new AssertionError();
                                if (h.activeOn(h.locale, d)) count++;
                            }
                            System.out.println(h.id + " " + count);
                        }
                    }
                }""" % rows,
        }
        got = run(files, "Run")
        self.assertEqual(got, {e["id"]: {"new_year": "16", "christmas": "3"}.get(e["id"], "1")
                               for e in events})

    def test_profile_is_scoped_and_counter_deduplicates(self):
        files = {
            "android/content/Context.java": """package android.content;
                public class Context {
                    public static final int MODE_PRIVATE = 0;
                    SharedPreferences p = new SharedPreferences();
                    public SharedPreferences getSharedPreferences(String file, int mode) {return p;}
                }""",
            "android/content/SharedPreferences.java": """package android.content;
                public class SharedPreferences extends java.util.HashMap<String,Object> {
                    public long getLong(String k,long d){return (long)getOrDefault(k,d);}
                    public String getString(String k,String d){return (String)getOrDefault(k,d);}
                    public SharedPreferences edit(){return this;}
                    public SharedPreferences putLong(String k,long v){put(k,v);return this;}
                    public SharedPreferences putString(String k,String v){put(k,v);return this;}
                    public void apply(){}
                }""",
            "android/os/SystemClock.java": """package android.os;
                public class SystemClock {public static long now; public static long elapsedRealtime(){return now;}}""",
            PACKAGE + "Run.java": """package cat.narezany.margyt;
                import android.content.Context;
                class Margy {static Context c=new Context(); static Context context(){return c;}}
                class Account {static String uid="a"; static String id(){return uid;}}
                class NativeRead {static Object get(Object post, String key){return post;}}
                class Text {static String pick(String ru,String uk,String en){return en;}}
                public class Run {
                    public static void main(String[] args) {
                        LocalProfile.set("gradient","-1,-2");
                        Account.uid="b";
                        if (LocalProfile.gradient(null)!=null) throw new AssertionError();
                        Account.uid="a";
                        if (LocalProfile.gradient(null)[1]!=-2) throw new AssertionError();
                        LocalProfile.set("gradient","");
                        if (LocalProfile.gradient(new int[]{1,2})!=null) throw new AssertionError();
                        Blocked.hidden("123");
                        Blocked.hidden("123");
                        Blocked.skipped("456", 30);
                        Blocked.skipped("456", 30);
                        Blocked.skipped("456", 90);
                        android.os.SystemClock.now=31000;
                        Blocked.hidden("123");
                        System.out.println("total " + Blocked.summary(Margy.c));
                    }
                }""",
        }
        for name in ("LocalProfile.java", "Blocked.java"):
            files[PACKAGE + name] = (Path(MOD) / name).read_text(encoding="utf-8")
        self.assertEqual(run(files, "Run")["total"].split(), ["Session", "4", "·", "All", "time", "4"])
