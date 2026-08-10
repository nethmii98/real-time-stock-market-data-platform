select symbol, window_start
from {{ ref('gold_stock_metrics_1m') }}
group by symbol, window_start
having count(*) > 1
