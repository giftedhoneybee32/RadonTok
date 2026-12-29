import concurrent.futures
import json
import pathlib
import sys
import tempfile
import types
import unittest
from unittest.mock import patch

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / 'server'))
try:
    import cgi
except ImportError:
    sys.modules.setdefault('cgi', types.ModuleType('cgi'))
import badges


class CrashDeliveryTests(unittest.TestCase):
    def test_duplicates_do_not_displace_distinct_reports(self):
        with tempfile.TemporaryDirectory() as room, patch.object(badges, 'CRASH_KEEP', 2), patch.object(
                badges, 'DB', str(pathlib.Path(room, 'db'))), patch.object(badges, 'CRASHED', {}):
            db = badges.connect()
            db.execute("CREATE TABLE crash(id INTEGER PRIMARY KEY, at INTEGER, mod TEXT, what TEXT, body TEXT)")
            self.addCleanup(db.close)

            def send(key):
                body = dict(id=key, stack='ANR', version='2.6')
                return badges.crash(body, json.dumps(body), 'local')

            self.assertEqual(send('older'), (200, {'ok': True}))
            with concurrent.futures.ThreadPoolExecutor(4) as pool:
                for answer in pool.map(send, ['retry'] * 8):
                    self.assertEqual(answer, (200, {'ok': True}))

            def keys():
                return [json.loads(row[0])['id'] for row in db.execute('SELECT body FROM crash ORDER BY id')]

            self.assertEqual(keys(), ['older', 'retry'])
            send('next')
            self.assertEqual(keys(), ['retry', 'next'])
            self.assertEqual(badges.crash({}, '{}', 'local')[0], 400)
