package com.portfolio.stockplatform.lakehouse;

import org.apache.iceberg.PartitionSpec;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IcebergTablesTest {
    @Test
    void definesVersionedTradeSchemaAndLayerSpecificPartitions() {
        assertThat(IcebergTables.TRADE_SCHEMA.columns()).hasSize(13);
        assertThat(IcebergTables.TRADE_SCHEMA.findField("event_id").isRequired()).isTrue();
        assertThat(IcebergTables.TRADE_SCHEMA.findField("lakehouse_written_at")).isNotNull();

        PartitionSpec bronze = IcebergTables.bronzeSpec();
        PartitionSpec silver = IcebergTables.silverSpec();
        assertThat(bronze.fields()).extracting(field -> field.transform().toString())
                .containsExactly("day");
        assertThat(silver.fields()).extracting(field -> field.transform().toString())
                .containsExactly("day", "bucket[16]");
    }
}
