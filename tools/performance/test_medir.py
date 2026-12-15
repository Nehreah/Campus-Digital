import copy
import unittest
from medir import startup_ms, pss_kib, summarize, compare


class PerformanceTest(unittest.TestCase):
    def test_start(self):
        self.assertEqual(startup_ms('Status: ok\nLaunchState: COLD\nTotalTime: 543\nWaitTime: 560'), 543)

    def test_warm(self):
        with self.assertRaises(ValueError):
            startup_ms('Status: ok\nLaunchState: WARM\nTotalTime: 1')

    def test_warning(self):
        with self.assertRaises(ValueError):
            startup_ms('Status: ok\nWarning: Activity not started\nTotalTime: 4')

    def test_no_time(self):
        for raw in ('Status: ok', 'Status: timeout\nTotalTime: 3', 'Status: ok\nTotalTime: 0', 'Status: ok\nTotalTime: 3\nTotalTime: 4'):
            with self.subTest(raw=raw), self.assertRaises(ValueError):
                startup_ms(raw)

    def test_memory(self):
        self.assertEqual(pss_kib(' TOTAL PSS: 53000 TOTAL RSS: 98000'), 53000)

    def test_memory_ambiguous(self):
        for raw in ('TOTAL RSS: 5', 'TOTAL PSS: 0', 'TOTAL PSS: 3\nTOTAL PSS: 4'):
            with self.subTest(raw=raw), self.assertRaises(ValueError):
                pss_kib(raw)

    def test_percentiles(self):
        self.assertEqual(summarize(list(range(1, 11))), {'n': 10, 'median': 5.5, 'p90': 9})

    def test_invalid_samples(self):
        for values in ([1]*9, [0]*10, [True]*10, [1.2]*10):
            with self.subTest(values=values), self.assertRaises(ValueError):
                summarize(values)

    def report(self):
        return dict(schema=1, package='com.example.app', activity='.MainActivity', device_model='Test', build_fingerprint='test', sdk='35', scenario='offline', settle_seconds=5, fixture='synthetic', variant='fossRelease', apk_sha256='a'*64, startup_ms=[1000]*10, pss_kib=[50000]*10)

    def test_compare(self):
        before = self.report()
        after = copy.deepcopy(before)
        after.update(startup_ms=[800]*10, pss_kib=[55000]*10, apk_sha256='b'*64)
        changes = compare(before, after)
        self.assertEqual(changes['startup_ms']['median_change_pct'], -20)
        self.assertEqual(changes['pss_kib']['p90_change_pct'], 10)

    def test_mismatch(self):
        for key, value in [('scenario','online'), ('sdk','34'), ('fixture','other'), ('variant','debug'), ('settle_seconds',3), ('apk_sha256','bad')]:
            with self.subTest(key=key), self.assertRaises(ValueError):
                compare(self.report(), dict(self.report(), **{key:value}))

    def test_sample_mismatch(self):
        with self.assertRaises(ValueError):
            compare(self.report(), dict(self.report(), startup_ms=[10]*11))

    def test_paired_samples(self):
        report = dict(self.report(), pss_kib=[1]*11)
        with self.assertRaises(ValueError):
            compare(report, report)


if __name__ == '__main__':
    unittest.main()
