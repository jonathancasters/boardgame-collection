#!/usr/bin/env bash
# Brings the website to the newest version tag on GitHub, like 1.1.0. Does nothing when it is already there.
# Meant for the crontab. When the new version does not work, the old one comes back, with its data.
set -euo pipefail

say() { echo "$(date '+%F %T') $*"; }

# At least one build on GitHub succeeded, and none is busy or failed
is_built() {
    curl -fsS "https://api.github.com/repos/$1/commits/$2/check-runs" | python3 -c '
import json, sys
try: runs = [run["conclusion"] for run in json.load(sys.stdin)["check_runs"]]
except ValueError: runs = []
sys.exit(not runs or any(result != "success" for result in runs))'
}

go_back() {
    say "Version $1 does not work. Going back to the previous one."
    git checkout -q "$2"
    docker compose stop app
    docker compose build -q app
    docker compose up --no-start app
    server/restore.sh --yes "$3"
    docker compose up -d --wait --wait-timeout 300
    say "The previous version runs again. Look at the messages above, fix it, and push a new tag."
}

main() {
    cd "$(dirname "$0")/.."
    exec 9> .git/update.lock
    flock -n 9 || exit 0

    git fetch -q --tags origin
    local version commit previous repository backup
    version=$(git tag -l --sort=-version:refname | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sed -n 1p)
    [ -n "$version" ] || exit 0
    commit=$(git rev-parse "$version^{commit}")
    # Already here, or tried before
    ! git merge-base --is-ancestor "$commit" HEAD || exit 0
    [ "$(cat .git/broken-version 2> /dev/null || true)" != "$commit" ] || exit 0

    git diff --quiet HEAD || { say "Somebody changed files on the server, so version $version has to wait. See: git status"; exit 1; }
    repository=$(git remote get-url origin | sed -E 's#^.*github\.com[:/]##; s#\.git$##')
    is_built "$repository" "$commit" || { say "Version $version waits for a successful build on GitHub."; exit 0; }

    say "Updating to version $version"
    previous=$(git symbolic-ref -q --short HEAD || git rev-parse HEAD)
    git checkout -q "$version"
    if ! docker compose build -q app; then
        echo "$commit" > .git/broken-version
        git checkout -q "$previous"
        say "Version $version could not be built. The website keeps running the previous version."
        exit 1
    fi

    # From here on nobody can change anything, so the backup misses nothing
    docker compose stop app
    if ! server/backup.sh; then
        echo "$commit" > .git/broken-version
        git checkout -q "$previous"
        docker compose start app
        say "The backup failed, so version $version was not installed."
        exit 1
    fi
    backup=$(find "${BACKUP_FOLDER:-$HOME/boardgames-backups}" -name 'boardgames-*.dump' | sort | tail -1)

    if docker compose up -d --wait --wait-timeout 300; then
        say "Version $version is online."
        docker image prune -f > /dev/null
        docker builder prune -f --filter until=720h > /dev/null
    else
        docker compose logs --tail 40 app
        echo "$commit" > .git/broken-version
        go_back "$version" "$previous" "$backup"
        exit 1
    fi
}

# In one piece, because this file itself changes during the update
main "$@"; exit
