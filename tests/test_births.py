import os
import re
import tempfile
import unittest

from margyt import dexpatch


def body(owner, name, code):
    return ".class public %s\n.super Ljava/lang/Object;\n\n.method %s\n%s.end method\n" % (owner, name, code)


class Births(unittest.TestCase):
    def patched(self, owner, name, code):
        with tempfile.TemporaryDirectory() as root:
            path = os.path.join(root, *owner[1:-1].split("/")) + ".smali"
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as handle:
                handle.write(body(owner, name, code))
            first = dexpatch.rewrite_births(root)
            with open(path, encoding="utf-8") as handle:
                return first, handle.read()

    def test_comment_row_is_handed_over_before_it_returns(self):
        owner = dexpatch.COMMENT_CELLS + "BaseCommentCell;"
        counts, text = self.patched(owner, "public onItemViewCreated()V", "    .registers 2\n    return-void\n")
        self.assertEqual({"comment row created": 1}, counts)
        self.assertLess(text.index("InkRow;->created"), text.index("return-void"))

    def test_header_row_comes_from_the_factory(self):
        counts, text = self.patched(dexpatch.PROFILE_FRONT, "public final cr(Lx;)V",
            "    .registers 7\n    new-instance v4, Landroid/widget/LinearLayout;\n"
            "    invoke-direct {v4, v0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V\n    return-void\n")
        self.assertEqual({"profile header row": 1}, counts)
        self.assertNotIn("LinearLayout;-><init>", text)
        self.assertIn("InkFront;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;\n\n    move-result-object v4", text)

    def test_every_way_out_of_a_screen_factory_shows_the_screen_to_the_mod(self):
        counts, text = self.patched("LX/03tY;", "public static final LIZIZ(Landroid/content/Context;ILandroid/view/ViewGroup;Z)Landroid/view/View;",
            "    .registers 19\n    return-object v3\n    :cond_1\n    return-object v0\n")
        self.assertEqual({"screen factory": 1}, counts)
        self.assertEqual(["v3", "v0"], re.findall(r"invoke-static/range \{(v\d) \.\. v\d\}, Lcat/narezany/margyt/Births;->handed", text))
        self.assertLess(text.index("handed"), text.index("return-object v3"))

    def test_a_synchronized_factory_counts_too(self):
        counts, _text = self.patched("LX/01JZ;", "public final declared-synchronized LJII(Landroid/content/Context;ILandroid/view/ViewGroup;)Landroid/view/View;",
            "    .registers 14\n    return-object v0\n")
        self.assertEqual({"screen factory": 1}, counts)

    def test_generated_layouts_and_their_stub_are_shown(self):
        for owner, name in (("LX/01SA;", "public static LIZ(LX/01S9;Landroid/content/Context;Landroid/view/ViewGroup;Z)Landroid/view/View;"),
                            ("LX/01SD;", "public final LIZIZ(Z)Landroid/view/View;")):
            counts, text = self.patched(owner, name, "    .registers 12\n    return-object v2\n")
            self.assertEqual({"screen factory": 1}, counts)
            self.assertIn("Births;->handed", text)

    def test_every_hook_has_its_method_in_the_mod(self):
        home = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "inject", "java")
        for _owner, _method, _label, _find, put in dexpatch.BIRTHS:
            where, name = re.search(r"L(cat/narezany/margyt/\w+);->(\w+)\(", put).groups()
            with open(os.path.join(home, where + ".java"), encoding="utf-8") as handle:
                self.assertRegex(handle.read(), r"public static [\w.]+ %s\(" % name)

    def test_a_changed_class_stops_the_build(self):
        with self.assertRaises(RuntimeError):
            self.patched(dexpatch.COMMENT_LIKE, "public final other()V", "    .registers 1\n    return-void\n")


if __name__ == "__main__":
    unittest.main()
