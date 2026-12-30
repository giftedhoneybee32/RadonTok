import os
import re
import unittest

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


class EngineGlueTest(unittest.TestCase):
    def test_the_hook_library_never_gets_an_address_on_the_stack(self):
        with open(os.path.join(HERE, "native", "margyhook", "margyhook.cpp"), encoding="utf-8") as handle:
            text = handle.read()
        calls = re.findall(r"sh_hook\((?!\*)([^;]*)\);", text)
        self.assertEqual(2, len(calls))
        for call in calls:
            self.assertNotIn("&", call)
        self.assertRegex(text, r"std::deque<void \*> originals;")


if __name__ == "__main__":
    unittest.main()
