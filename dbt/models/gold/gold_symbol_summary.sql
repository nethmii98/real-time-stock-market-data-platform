select
    symbol,
    count(*) as trade_count,
    sum(size) as total_volume,
    min(source_timestamp) as first_trade_at,
    max(source_timestamp) as last_trade_at,
    min(price) as minimum_price,
    max(price) as maximum_price,
    sum(price * size) / nullif(sum(size), 0) as vwap,
    current_timestamp as calculated_at
from {{ ref('stg_stock_trades') }}
group by symbol
