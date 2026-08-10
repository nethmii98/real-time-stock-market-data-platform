select
    event_id,
    event_type,
    symbol,
    price,
    size,
    exchange,
    source_timestamp,
    ingested_at,
    processed_at,
    source,
    feed,
    schema_version,
    lakehouse_written_at
from {{ source('silver', 'stock_trades') }}
