#!/usr/bin/env bash
# Gets the security fixes of everything around the app: the database, Java and the Linux in the containers.
# Meant for the crontab, once a week at night. The website is away for a minute or so.
set -euo pipefail

say() { echo "$(date '+%F %T') $*"; }

cd "$(dirname "$0")/.."
exec 9> .git/update.lock
flock -w 3600 9
[ ! -e .git/update-in-progress ] || { say "An update was interrupted. That has to be finished first, see server/update.sh."; exit 1; }

docker compose pull -q --ignore-buildable
docker tag boardgames-app boardgames-app:previous
docker compose build -q --pull app
if ! docker compose up -d --no-build --wait --wait-timeout 300; then
    docker tag boardgames-app:previous boardgames-app
    docker compose up -d --no-build
    say "The website did not start with the newest Java and Linux, so the app runs on the old ones again."
    exit 1
fi
docker image prune -f > /dev/null
say "Everything around the app is up to date."
