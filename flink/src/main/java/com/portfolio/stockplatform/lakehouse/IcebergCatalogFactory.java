package com.portfolio.stockplatform.lakehouse;

import com.portfolio.stockplatform.config.IcebergJobConfig;
import org.apache.iceberg.flink.CatalogLoader;

public final class IcebergCatalogFactory {
    private IcebergCatalogFactory() {
    }

    public static CatalogLoader loader(IcebergJobConfig config) {
        return CatalogLoader.rest(config.catalogName(),
                new org.apache.hadoop.conf.Configuration(), config.catalogProperties());
    }
}
