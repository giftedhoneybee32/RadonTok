import os
import re
import unittest

from test_calm_runtime import MOD, run

VIEW = """package android.view; import java.util.*;
public class View { public interface OnAttachStateChangeListener { void onViewAttachedToWindow(View v); void onViewDetachedFromWindow(View v); }
 final Map<Integer, Object> tags = new HashMap<>(); final List<OnAttachStateChangeListener> ears = new ArrayList<>(); public boolean on; public int asked;
 public Object getTag(int k) { asked++; return tags.get(k); } public void setTag(int k, Object v) { if (v == null) tags.remove(k); else tags.put(k, v); }
 public void addOnAttachStateChangeListener(OnAttachStateChangeListener l) { ears.add(l); } public void removeOnAttachStateChangeListener(OnAttachStateChangeListener l) { ears.remove(l); }
 public boolean isAttachedToWindow() { return on; }
 public void attach() { on = true; for (OnAttachStateChangeListener l : new ArrayList<>(ears)) l.onViewAttachedToWindow(this); }
 public void detach() { on = false; for (OnAttachStateChangeListener l : new ArrayList<>(ears)) l.onViewDetachedFromWindow(this); } }"""

MAIN = """package cat.narezany.margyt;
import android.view.View; import java.util.*;
public class Run {
    static int walk(Map<View, String> map) { int n = 0; for (Map.Entry<View, String> one : map.entrySet()) n++; return n; }
    public static void main(String[] args) {
        ViewMap<View, String> map = new ViewMap<>();
        View a = new View(), b = new View();
        a.attach();
        map.put(a, "a");
        map.put(b, "b");
        System.out.println("first_walk_sees_all " + walk(map));
        System.out.println("next_only_what_is_on_screen " + walk(map));
        int before = b.asked;
        for (int i = 0; i < 400; i++) { android.os.SystemClock.now += 8; walk(map); }
        System.out.println("gone_view_was_asked " + (b.asked - before));
        System.out.println("still_known " + map.get(b) + "," + map.containsKey(b) + "," + map.size());
        b.attach();
        System.out.println("back_on_screen " + walk(map));
        a.detach();
        System.out.println("left " + walk(map) + "," + map.get(a));
        android.os.SystemClock.now += 5000;
        System.out.println("seldom_all " + walk(map));
        for (Iterator<Map.Entry<View, String>> it = map.entrySet().iterator(); it.hasNext(); ) if (it.next().getKey() == b) it.remove();
        System.out.println("removed " + map.containsKey(b) + "," + b.ears());
        Set<View> set = Collections.newSetFromMap(new ViewMap<View, Boolean>());
        set.add(a); set.add(a);
        System.out.println("set " + set.contains(a) + "," + set.remove(a) + "," + set.contains(a));
        Herd<String> herd = new Herd<>();
        View host = new View();
        herd.add("x", host);
        int off = herd.now().size();
        host.attach(); host.attach();
        int on = herd.now().size();
        host.detach();
        System.out.println("herd " + off + "," + on + "," + herd.now().size());
    }
}
"""


class ViewMapTest(unittest.TestCase):
    def test_what_left_the_screen_is_kept_but_not_asked(self):
        files = {"android/view/View.java": VIEW.replace("public boolean isAttachedToWindow", "public int ears() { return ears.size(); } public boolean isAttachedToWindow"),
                 "android/os/SystemClock.java": "package android.os; public class SystemClock { public static long now = 100; public static long uptimeMillis() { return now; } }"}
        for name in ("ViewMap.java", "Herd.java"):
            with open(os.path.join(MOD, name), encoding="utf-8") as handle:
                files["cat/narezany/margyt/" + name] = handle.read()
        files["cat/narezany/margyt/Run.java"] = MAIN
        got = run(files, "Run")
        self.assertEqual({"first_walk_sees_all": "2", "next_only_what_is_on_screen": "1", "gone_view_was_asked": "0", "still_known": "b,true,2",
                          "back_on_screen": "2", "left": "1,a", "seldom_all": "2", "removed": "false,0", "set": "true,true,false", "herd": "0,1,0"}, got)

    def test_no_weak_list_is_walked_on_a_frame(self):
        with open(os.path.join(MOD, "Grave.java"), encoding="utf-8") as handle:
            plots = set(re.findall(r'"(\w+)"', handle.read().split("PLOTS = {")[1].split("};")[0]))
        for name in sorted(os.listdir(MOD)):
            if not name.endswith(".java") or name in ("Grave.java", "LeakWatch.java"):
                continue
            with open(os.path.join(MOD, name), encoding="utf-8") as handle:
                text = handle.read()
            weak = re.search(r"^    (?:private |public |final |volatile )*static [^;(]*Weak(?:Reference|HashMap)<", text, re.M)
            if weak:
                self.assertIn(name[:-5], plots, "a static weak holder is not cleaned when a screen closes")
            self.assertNotRegex(text, r"static final (?:java\.util\.)?ArrayList<(?:java\.lang\.ref\.)?WeakReference<(?:Row|InkRow|Hang|Head|Foot|Blob|Swell)>>")


if __name__ == "__main__":
    unittest.main()
