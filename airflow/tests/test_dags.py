import os
import unittest

from airflow.models import DagBag


class DagIntegrityTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.dagbag = DagBag(dag_folder=os.environ.get("AIRFLOW__CORE__DAGS_FOLDER", "/opt/airflow/dags"))

    def test_no_import_errors(self):
        self.assertEqual({}, self.dagbag.import_errors)

    def test_expected_dags_exist(self):
        self.assertEqual(
            {"historical_stock_backfill", "iceberg_table_maintenance", "dbt_analytics_refresh"},
            set(self.dagbag.dags),
        )

    def test_historical_backfill_order(self):
        dag = self.dagbag.dags["historical_stock_backfill"]
        self.assertEqual(
            {"spark_backfill"},
            dag.get_task("extract_historical_trades").downstream_task_ids,
        )
        self.assertEqual(2, dag.get_task("spark_backfill").retries)
        self.assertEqual(1, dag.max_active_runs)

    def test_scheduled_dags_disable_catchup(self):
        for dag_id in ("iceberg_table_maintenance", "dbt_analytics_refresh"):
            self.assertFalse(self.dagbag.dags[dag_id].catchup)


if __name__ == "__main__":
    unittest.main()
