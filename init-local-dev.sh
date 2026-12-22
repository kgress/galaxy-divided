#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${REPO_ROOT}/.env"
DEV_YAML="${REPO_ROOT}/src/main/resources/application-dev.yaml"

ENV_EXISTS=0
YAML_EXISTS=0

if [[ -e "$ENV_FILE" ]]; then
  echo "Exists: ${ENV_FILE} (skipping creation)"
  ENV_EXISTS=1
fi

if [[ -e "$DEV_YAML" ]]; then
  echo "Exists: ${DEV_YAML} (skipping creation)"
  YAML_EXISTS=1
fi

if (( ENV_EXISTS == 1 && YAML_EXISTS == 1 )); then
  echo "Both local config files already exist. Nothing was created."
  exit 0
fi

echo "Setting up missing local Galaxy Divided configuration..."

POSTGRES_DB="galaxydivided"

POSTGRES_USER=""
read -r -p "Local PostgreSQL username [admin]: " POSTGRES_USER
POSTGRES_USER="${POSTGRES_USER//$'\r'/}"
POSTGRES_USER="${POSTGRES_USER:-admin}"

POSTGRES_PASSWORD=""
read -r -p "Local PostgreSQL password [password]: " POSTGRES_PASSWORD
POSTGRES_PASSWORD="${POSTGRES_PASSWORD//$'\r'/}"
POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-password}"

if (( ENV_EXISTS == 0 )); then
  cat > "$ENV_FILE" <<EOF
POSTGRES_USER=${POSTGRES_USER}
POSTGRES_PASSWORD=${POSTGRES_PASSWORD}
POSTGRES_DB=${POSTGRES_DB}
EOF
  chmod 600 "$ENV_FILE"
  echo "Created ${ENV_FILE}"
fi

if (( YAML_EXISTS == 0 )); then
  mkdir -p "$(dirname "$DEV_YAML")"
  cat > "$DEV_YAML" <<EOF
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/${POSTGRES_DB}
    username: ${POSTGRES_USER}
    password: ${POSTGRES_PASSWORD}
    driver-class-name: org.postgresql.Driver

galaxydivided:
  assets:
    sync-enabled: true
EOF
  chmod 600 "$DEV_YAML"
  echo "Created ${DEV_YAML}"
fi

echo "Done. Run 'docker compose up -d' when ready."
