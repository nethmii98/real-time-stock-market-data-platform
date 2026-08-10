import os
import sys
import unittest
from unittest.mock import patch

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "jobs"))

from common import positive_int_env, required_env
from maintenance import ALLOWED_TABLES


class ConfigurationTest(unittest.TestCase):
    def test_required_env_rejects_blank(self):
        with patch.dict(os.environ, {"TEST_REQUIRED": "  "}):
            with self.assertRaisesRegex(ValueError, "TEST_REQUIRED"):
                required_env("TEST_REQUIRED")

    def test_positive_int_uses_default(self):
        with patch.dict(os.environ, {}, clear=True):
            self.assertEqual(168, positive_int_env("RETENTION", 168))

    def test_positive_int_rejects_zero(self):
        with patch.dict(os.environ, {"RETENTION": "0"}):
            with self.assertRaisesRegex(ValueError, "greater than zero"):
                positive_int_env("RETENTION", 168)

    def test_maintenance_table_allowlist(self):
        self.assertIn("silver.stock_trades", ALLOWED_TABLES)
        self.assertNotIn("system.metadata", ALLOWED_TABLES)


if __name__ == "__main__":
    unittest.main()
