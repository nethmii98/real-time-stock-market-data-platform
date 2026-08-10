package com.portfolio.stockplatform.validation;

import com.portfolio.stockplatform.model.StockTrade;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TradeValidator {

    private static final Set<Integer> SUPPORTED_SCHEMA_VERSIONS =
            Set.of(1);

    private TradeValidator() {
        // Utility class.
    }

    public static List<String> validate(StockTrade trade) {
        List<String> errors = new ArrayList<>();

        if (trade == null) {
            errors.add("trade must not be null");
            return errors;
        }

        if (isBlank(trade.getEventId())) {
            errors.add("event_id must not be empty");
        }

        if (!"trade".equals(trade.getEventType())) {
            errors.add("event_type must equal trade");
        }

        if (isBlank(trade.getSymbol())) {
            errors.add("symbol must not be empty");
        }

        if (trade.getPrice() == null) {
            errors.add("price is required");
        } else if (trade.getPrice().signum() <= 0) {
            errors.add("price must be greater than zero");
        }

        if (trade.getSize() == null) {
            errors.add("size is required");
        } else if (trade.getSize().signum() <= 0) {
            errors.add("size must be greater than zero");
        }

        if (trade.getSourceTimestamp() == null) {
            errors.add("source_timestamp must be valid");
        }

        if (trade.getIngestedAt() == null) {
            errors.add("ingested_at must be valid");
        }

        if (isBlank(trade.getSource())) {
            errors.add("source must not be empty");
        }

        if (trade.getSchemaVersion() == null) {
            errors.add("schema_version is required");
        } else if (!SUPPORTED_SCHEMA_VERSIONS.contains(
                trade.getSchemaVersion()
        )) {
            errors.add(
                    "unsupported schema_version: "
                            + trade.getSchemaVersion()
            );
        }

        return errors;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}