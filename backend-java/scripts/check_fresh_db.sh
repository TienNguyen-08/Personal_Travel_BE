#!/usr/bin/env bash
set -euo pipefail

backend_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$backend_root"

test_env="$(mktemp)"
chmod 600 "$test_env"
compose_project="be002-$(date +%s)-$$"

cleanup() {
  docker compose --env-file "$test_env" --project-name "$compose_project" down -v --remove-orphans >/dev/null 2>&1 || true
  rm -f "$test_env"
}
trap cleanup EXIT

db_password="$(openssl rand -hex 24)"
cat > "$test_env" <<EOF
DB_NAME=travel_planner_test
DB_USER=travel_planner_test
DB_PASSWORD=$db_password
DB_PORT=0
EOF

docker compose --env-file "$test_env" --project-name "$compose_project" up -d --wait db
mapped_address="$(docker compose --env-file "$test_env" --project-name "$compose_project" port db 5432)"
mapped_port="${mapped_address##*:}"

DB_HOST=127.0.0.1 DB_PORT="$mapped_port" DB_NAME=travel_planner_test \
  DB_USER=travel_planner_test DB_PASSWORD="$db_password" RUN_DB_TESTS=true \
  ./gradlew test --rerun-tasks --tests com.travelplanner.DatabaseMigrationTest
