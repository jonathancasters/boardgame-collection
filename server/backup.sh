#!/usr/bin/env bash
# Makes a database dump, proves that it can be restored, and copies it off the server.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."

folder="${BACKUP_FOLDER:-$HOME/boardgames-backups}"
file="$folder/boardgames-$(date +%Y-%m-%d-%H%M%S).dump"
mkdir -p "$folder"
trap 'rm -f "$file.part"' EXIT
# One at a time, because they share the scratch database
exec 8> "$folder/.lock"
flock -w 3600 8

in_db() { docker compose exec -T db "$@" < "${input:-/dev/null}"; }

in_db pg_dump -U boardgames -Fc boardgames > "$file.part"

in_db dropdb -U boardgames --if-exists backup_check
in_db createdb -U boardgames backup_check
input="$file.part" in_db pg_restore -U boardgames -d backup_check --exit-on-error
games=$(in_db psql -U boardgames -d backup_check -Atc "select count(*) from games")
in_db dropdb -U boardgames backup_check

mv "$file.part" "$file"
find "$folder" -name 'boardgames-*.dump' -mtime +30 -delete

if [ -n "${BACKUP_REMOTE:-}" ]; then
    rclone copy "$folder" "$BACKUP_REMOTE"
    # Also there, because friends are told that backups forget them after 30 days
    rclone delete --min-age 31d --include "boardgames-*.dump" "$BACKUP_REMOTE"
    echo "Backup of $games games made, checked and copied to $BACKUP_REMOTE: $file"
else
    echo "Backup of $games games made and checked: $file"
    echo "WARNING: BACKUP_REMOTE is not set, so this backup exists only on this server" >&2
fi
