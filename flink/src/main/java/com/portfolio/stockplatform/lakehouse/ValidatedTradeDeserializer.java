package com.portfolio.stockplatform.lakehouse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.portfolio.stockplatform.model.StockTrade;
import org.apache.flink.api.common.functions.MapFunction;

public class ValidatedTradeDeserializer implements MapFunction<String, StockTrade> {
    private transient ObjectMapper mapper;

    @Override
    public StockTrade map(String value) throws Exception {
        if (mapper == null) {
            mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        }
        return mapper.readValue(value, StockTrade.class);
    }
}
