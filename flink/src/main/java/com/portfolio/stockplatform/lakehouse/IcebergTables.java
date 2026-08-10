package com.portfolio.stockplatform.lakehouse;

import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Table;
import org.apache.iceberg.TableProperties;
import org.apache.iceberg.catalog.Catalog;
import org.apache.iceberg.catalog.Namespace;
import org.apache.iceberg.catalog.TableIdentifier;
import org.apache.iceberg.types.Types;

import java.util.Map;

public final class IcebergTables {
    public static final Namespace BRONZE_NAMESPACE = Namespace.of("bronze");
    public static final Namespace SILVER_NAMESPACE = Namespace.of("silver");
    public static final TableIdentifier BRONZE_TRADES =
            TableIdentifier.of(BRONZE_NAMESPACE, "stock_trades");
    public static final TableIdentifier SILVER_TRADES =
            TableIdentifier.of(SILVER_NAMESPACE, "stock_trades");

    public static final Schema TRADE_SCHEMA = new Schema(
            Types.NestedField.required(1, "event_id", Types.StringType.get()),
            Types.NestedField.required(2, "event_type", Types.StringType.get()),
            Types.NestedField.required(3, "symbol", Types.StringType.get()),
            Types.NestedField.required(4, "price", Types.DecimalType.of(18, 6)),
            Types.NestedField.required(5, "size", Types.DecimalType.of(18, 6)),
            Types.NestedField.optional(6, "exchange", Types.StringType.get()),
            Types.NestedField.required(7, "source_timestamp", Types.TimestampType.withZone()),
            Types.NestedField.required(8, "ingested_at", Types.TimestampType.withZone()),
            Types.NestedField.required(9, "processed_at", Types.TimestampType.withZone()),
            Types.NestedField.required(10, "source", Types.StringType.get()),
            Types.NestedField.optional(11, "feed", Types.StringType.get()),
            Types.NestedField.required(12, "schema_version", Types.IntegerType.get()),
            Types.NestedField.required(13, "lakehouse_written_at", Types.TimestampType.withZone())
    );

    private IcebergTables() {
    }

    public static void ensureTables(Catalog catalog) {
        ensureNamespace(catalog, BRONZE_NAMESPACE);
        ensureNamespace(catalog, SILVER_NAMESPACE);
        createIfMissing(catalog, BRONZE_TRADES, bronzeSpec());
        createIfMissing(catalog, SILVER_TRADES, silverSpec());
    }

    static PartitionSpec bronzeSpec() {
        return PartitionSpec.builderFor(TRADE_SCHEMA).day("ingested_at").build();
    }

    static PartitionSpec silverSpec() {
        return PartitionSpec.builderFor(TRADE_SCHEMA)
                .day("source_timestamp").bucket("symbol", 16).build();
    }

    private static void ensureNamespace(Catalog catalog, Namespace namespace) {
        if (catalog instanceof org.apache.iceberg.catalog.SupportsNamespaces namespaces
                && !namespaces.namespaceExists(namespace)) {
            namespaces.createNamespace(namespace);
        }
    }

    private static void createIfMissing(Catalog catalog, TableIdentifier identifier,
            PartitionSpec partitionSpec) {
        if (!catalog.tableExists(identifier)) {
            catalog.createTable(identifier, TRADE_SCHEMA, partitionSpec, Map.of(
                    TableProperties.FORMAT_VERSION, "2",
                    TableProperties.DEFAULT_FILE_FORMAT, "parquet",
                    TableProperties.WRITE_TARGET_FILE_SIZE_BYTES, "134217728"
            ));
        }
    }

    public static Table load(Catalog catalog, TableIdentifier identifier) {
        return catalog.loadTable(identifier);
    }
}
