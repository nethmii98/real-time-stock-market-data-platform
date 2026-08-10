package com.portfolio.stockplatform.processing;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeduplicationFunctionTest {
    @Test
    void removesEventsWhoseKeyedStateIsAlreadySeen() {
        assertThat(DeduplicationFunction.isDuplicate(true)).isTrue();
        assertThat(DeduplicationFunction.isDuplicate(false)).isFalse();
        assertThat(DeduplicationFunction.isDuplicate(null)).isFalse();
    }
}
