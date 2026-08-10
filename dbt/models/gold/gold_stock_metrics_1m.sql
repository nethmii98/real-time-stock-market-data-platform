with trades as (
    select
        symbol,
        date_trunc('minute', source_timestamp) as window_start,
        event_id,
        price,
        size,
        source_timestamp
    from {{ ref('stg_stock_trades') }}
)

select
    symbol,
    window_start,
    window_start + interval '1' minute as window_end,
    count(*) as trade_count,
    sum(size) as total_volume,
    min_by(price, row(source_timestamp, event_id)) as open_price,
    max(price) as high_price,
    min(price) as low_price,
    max_by(price, row(source_timestamp, event_id)) as close_price,
    avg(price) as average_price,
    sum(price * size) / nullif(sum(size), 0) as vwap,
    current_timestamp as calculated_at
from trades
group by symbol, window_start
