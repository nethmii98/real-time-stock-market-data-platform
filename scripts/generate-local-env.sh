#!/usr/bin/env bash
set -euo pipefail

if [[ -e .env ]]; then
  echo ".env already exists; refusing to overwrite it." >&2
  exit 1
fi

cp .env.example .env

replace() {
  local name=$1 value=$2
  sed -i.bak "s|^${name}=.*|${name}=${value}|" .env
}

replace MINIO_ROOT_PASSWORD "$(openssl rand -hex 24)"
replace AIRFLOW_DATABASE_PASSWORD "$(openssl rand -hex 24)"
replace AIRFLOW_ADMIN_PASSWORD "$(openssl rand -hex 24)"
replace AIRFLOW_FERNET_KEY "$(openssl rand -base64 32 | tr '+/' '-_' | tr -d '=')="
replace AIRFLOW_JWT_SECRET "$(openssl rand -hex 32)"
replace GRAFANA_ADMIN_PASSWORD "$(openssl rand -hex 24)"
replace SUPERSET_ADMIN_PASSWORD "$(openssl rand -hex 24)"
replace SUPERSET_SECRET_KEY "$(openssl rand -hex 48)"
replace SUPERSET_DATABASE_PASSWORD "$(openssl rand -hex 24)"
rm .env.bak
chmod 600 .env

echo "Created .env with generated local service secrets. Add Alpaca credentials manually."

