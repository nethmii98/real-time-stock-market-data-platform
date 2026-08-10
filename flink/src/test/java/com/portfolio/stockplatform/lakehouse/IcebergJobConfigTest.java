package com.portfolio.stockplatform.lakehouse;

import com.portfolio.stockplatform.config.IcebergJobConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IcebergJobConfigTest {
    @Test
    void buildsMinioS3FileIoProperties() {
        IcebergJobConfig config = new IcebergJobConfig("kafka:29092", "validated", "group",
                "lakehouse", "http://iceberg-rest:8181", "s3://warehouse/iceberg", "http://minio:9000",
                "access", "secret", "us-east-1", 10_000);
        assertThat(config.catalogProperties())
                .containsEntry("uri", "http://iceberg-rest:8181")
                .containsEntry("io-impl", "org.apache.iceberg.aws.s3.S3FileIO")
                .containsEntry("s3.path-style-access", "true")
                .containsEntry("s3.endpoint", "http://minio:9000");
    }
}
