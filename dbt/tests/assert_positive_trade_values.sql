select event_id
from {{ ref('stg_stock_trades') }}
where price <= 0 or size <= 0
