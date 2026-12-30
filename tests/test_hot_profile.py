import os
import struct
import subprocess
import sys
import tempfile
import unittest
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, ROOT)
from margyt import hotlist

SMALI = """.class public Lt/A;
.super Ljava/lang/Object;
.method public static cold()V
    .registers 1
    return-void
.end method
.method public static hot(ILjava/lang/String;)Z
    .registers 3
    const/4 v0, 0x1
    return v0
.end method
.method public static start()V
    .registers 1
    invoke-static {}, Lt/A;->cold()V
    return-void
.end method
"""
LINES = [b"Lt/A;", b"Lt/Gone;", b"[Lt/A;", b"HPLt/A;->hot(ILjava/lang/String;)Z+]Lt/A;Lt/A;", b"HSPLt/A;->start()V", b"PLt/A;->cold()V", b"HPLt/Gone;->x()V"]


def sections(blob):
    found = {}
    for i in range(struct.unpack_from("<I", blob, 8)[0]):
        kind, at, size, full = struct.unpack_from("<4I", blob, 12 + 16 * i)
        found[kind] = zlib.decompress(blob[at:at + size])
        assert len(found[kind]) == full
    return found


class Profile(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.room = tempfile.TemporaryDirectory()
        source, out = os.path.join(cls.room.name, "A.smali"), os.path.join(cls.room.name, "a.dex")
        with open(source, "w") as handle:
            handle.write(SMALI)
        subprocess.run(["java", "-cp", os.path.join(ROOT, "tools", "smali.jar"), "com.android.tools.smali.smali.Main", "a", source, "-o", out], check=True)
        with open(out, "rb") as handle:
            cls.dex = handle.read()

    @classmethod
    def tearDownClass(cls):
        cls.room.cleanup()

    def test_only_what_exists_gets_in(self):
        blob, classes, methods, asked = hotlist.profile([("classes7.dex", self.dex)], LINES)
        self.assertEqual((classes, methods, asked), (1, 2, 3))
        self.assertTrue(blob.startswith(b"pro\x00015\x00"))
        part = sections(blob)
        count, crc, types, total, size = struct.unpack_from("<HIIIH", part[0])
        self.assertEqual((count, crc), (1, zlib.crc32(self.dex) & 0xffffffff))
        self.assertEqual(part[0][16:16 + size], b"base.apk!classes7.dex")
        dex = hotlist.Dex(self.dex)
        self.assertEqual((types, total), (dex.types, dex.methods))
        self.assertEqual(dex.type(struct.unpack_from("<3H", part[2])[2]), b"Lt/A;")

    def test_methods_point_at_the_right_names(self):
        part = sections(hotlist.profile([("classes.dex", self.dex)], LINES)[0])[3]
        dex = hotlist.Dex(self.dex)
        slot, size, flags = struct.unpack_from("<HIH", part)
        marks = (2 * dex.methods + 7) // 8
        self.assertEqual((slot, flags, size), (0, 7, 2 + marks + 8))
        first, _, step, _ = struct.unpack_from("<4H", part, 8 + marks)
        names = [dex.string(struct.unpack_from("<I", self.dex, dex.method_at + 8 * i + 4)[0]) for i in (first, first + step)]
        self.assertEqual(names, [b"hot", b"start"])
        started = [i for i in range(dex.methods) if part[8 + (i >> 3)] >> (i & 7) & 1]
        self.assertEqual(started, [first + step])

    def test_same_input_same_bytes(self):
        one = hotlist.profile([("classes.dex", self.dex)], LINES)[0]
        self.assertEqual(one, hotlist.profile([("classes.dex", self.dex)], LINES)[0])


if __name__ == "__main__":
    unittest.main()
