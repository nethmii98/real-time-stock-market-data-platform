import unittest
import sys

sys.path.insert(0, "/opt/stock-platform/airflow/include")

from historical_extract import parse_timestamp


class HistoricalExtractTest(unittest.TestCase):
    def test_parse_timestamp_normalizes_utc(self):
        self.assertEqual("2026-01-02T12:30:00+00:00", parse_timestamp("2026-01-02T14:30:00+02:00").isoformat())

    def test_parse_timestamp_assumes_utc_for_naive_values(self):
        self.assertEqual("+00:00", parse_timestamp("2026-01-02T14:30:00").isoformat()[-6:])
