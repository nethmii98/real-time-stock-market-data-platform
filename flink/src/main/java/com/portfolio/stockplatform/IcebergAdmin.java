package com.portfolio.stockplatform;

import com.portfolio.stockplatform.config.IcebergJobConfig;
import com.portfolio.stockplatform.lakehouse.IcebergCatalogFactory;
import com.portfolio.stockplatform.lakehouse.IcebergTables;
import org.apache.iceberg.Snapshot;
import org.apache.iceberg.Table;
import org.apache.iceberg.data.IcebergGenerics;
import org.apache.iceberg.io.CloseableIterable;

public final class IcebergAdmin {
    private IcebergAdmin() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: IcebergAdmin init|inspect|evolve");
        }
        var catalog = IcebergCatalogFactory.loader(IcebergJobConfig.fromEnvironment()).loadCatalog();
        IcebergTables.ensureTables(catalog);
        switch (args[0]) {
            case "init" -> System.out.println("Iceberg tables initialized");
            case "inspect" -> {
                inspect(catalog.loadTable(IcebergTables.BRONZE_TRADES));
                inspect(catalog.loadTable(IcebergTables.SILVER_TRADES));
            }
            case "evolve" -> evolve(catalog.loadTable(IcebergTables.SILVER_TRADES));
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    private static void evolve(Table table) {
        if (table.schema().findField("data_quality_status") == null) {
            table.updateSchema().addColumn("data_quality_status",
                    org.apache.iceberg.types.Types.StringType.get()).commit();
            System.out.println("Added optional silver.stock_trades.data_quality_status");
        } else {
            System.out.println("Schema evolution already applied");
        }
    }

    private static void inspect(Table table) throws Exception {
        System.out.printf("table=%s schema_id=%d snapshots=", table.name(),
                table.schema().schemaId());
        int snapshotCount = 0;
        for (Snapshot ignored : table.snapshots()) {
            snapshotCount++;
        }
        System.out.println(snapshotCount);
        for (Snapshot snapshot : table.snapshots()) {
            long rows = count(table, snapshot.snapshotId());
            System.out.printf("table=%s snapshot_id=%d committed_at=%d rows=%d%n",
                    table.name(), snapshot.snapshotId(), snapshot.timestampMillis(), rows);
        }
    }

    private static long count(Table table, long snapshotId) throws Exception {
        long rows = 0;
        try (CloseableIterable<org.apache.iceberg.data.Record> records =
                     IcebergGenerics.read(table).useSnapshot(snapshotId).build()) {
            for (var ignored : records) {
                rows++;
            }
        }
        return rows;
    }
}
