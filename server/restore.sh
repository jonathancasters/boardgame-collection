#!/usr/bin/env bash
# Replaces everything in the app with a backup. Usage: server/restore.sh <file>
set -euo pipefail
file=$(realpath "${1:?Usage: server/restore.sh <file>}")
cd "$(dirname "$0")/.."

read -rp "This replaces all current data with $(basename "$file"). Type yes to go on: " answer
[ "$answer" = yes ] || exit 1

in_db() { docker compose exec -T db "$@" < "${input:-/dev/null}"; }

in_db dropdb -U boardgames --if-exists restored
in_db createdb -U boardgames restored
input="$file" in_db pg_restore -U boardgames -d restored --exit-on-error

old="before_restore_$(date +%Y%m%d%H%M%S)"
trap 'docker compose start app' EXIT
docker compose stop app
in_db psql -U boardgames -d postgres -v ON_ERROR_STOP=1 --single-transaction \
    -c "alter database boardgames rename to $old" -c "alter database restored rename to boardgames"
echo "Restored. The old data is still there as the database $old."
