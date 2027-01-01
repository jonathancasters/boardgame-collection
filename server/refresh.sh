#!/usr/bin/env bash
# Gets the security fixes of everything around the app: the database, Java and the Linux in the containers.
# Meant for the crontab, once a week at night. The website is away for a minute or so.
set -euo pipefail

say() { echo "$(date '+%F %T') $*"; }

cd "$(dirname "$0")/.."
exec 9> .git/update.lock
flock -w 3600 9
[ ! -e .git/update-in-progress ] || { say "An update was interrupted. That has to be finished first, see server/update.sh."; exit 1; }

server/backup.sh
# Docker forgets an image without a name, so the ones in use get a second name
for service in $(docker compose config --services); do
    image=$(docker inspect -f '{{.Image}}' "$(docker compose ps -aq "$service")")
    docker tag "$image" "boardgames-before:$service"
done
docker compose pull -q --ignore-buildable
BUILT_FROM=$(git rev-parse HEAD) docker compose build -q --pull app
if ! docker compose up -d --no-build --wait --wait-timeout 300; then
    for service in $(docker compose config --services); do
        docker tag "boardgames-before:$service" "$(docker inspect -f '{{.Config.Image}}' "$(docker compose ps -aq "$service")")"
    done
    docker compose up -d --no-build || true
    say "The website did not start with the newest images, so everything goes back to the old ones."
    exit 1
fi
docker image prune -f > /dev/null
say "Everything around the app is up to date."
