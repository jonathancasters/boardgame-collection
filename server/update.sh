#!/usr/bin/env bash
# Brings the website to the newest version tag on GitHub, like 1.1.0. Does nothing when that version already runs.
# Meant for the crontab. When the new version does not work, the old one comes back, with its data.
set -euo pipefail

# The name in compose.yaml
image=boardgames-app
# Tried before, and it did not work
broken=.git/broken-version
# Only there while the website is being replaced. The next run finishes what was interrupted.
progress=.git/update-in-progress

say() { echo "$(date '+%F %T') $*"; }

# At least one build on GitHub succeeded, and none is busy or failed. Checks with another name do not count.
is_built() {
    curl -fsS --max-time 30 "https://api.github.com/repos/$1/commits/$2/check-runs" | python3 -c '
import json, sys
try: runs = [run["conclusion"] for run in json.load(sys.stdin)["check_runs"] if run["name"] == "build"]
except ValueError: runs = []
sys.exit(not runs or any(result != "success" for result in runs))'
}

# Only checked when this server knows the release key, see docs/setup.md
is_signed() {
    local signers="${RELEASE_SIGNERS:-$HOME/.config/boardgames-release-signers}"
    [ ! -e "$signers" ] || git -c gpg.format=ssh -c gpg.ssh.allowedSignersFile="$signers" verify-tag "$1" > /dev/null 2>&1
}

# The commit that container $1 was built from. The files here can be newer, for example after a "git pull" without a build.
# Without a label it was built by hand, and then it is what the files were at that moment.
built_from() {
    local label image built_at
    label=$(docker inspect -f '{{index .Config.Labels "boardgames.commit"}}' "$1") || return 1
    [ -z "$label" ] || { echo "$label"; return; }
    image=$(docker inspect -f '{{.Image}}' "$1") || return 1
    # Every build gives the image its name again, also when nothing changed. A restart does not.
    built_at=$(docker image inspect -f '{{.Metadata.LastTagTime.Unix}}' "$image") || return 1
    git rev-parse -q --verify "HEAD@{$(date -d "@$built_at" '+%F %T %z')}^{commit}" 2> /dev/null
}

remember() { printf '%s=%q\n' "$1" "${!1}" >> "$progress"; }

start() { docker compose up -d --no-build --wait --wait-timeout 300; }

# Uses what is remembered: version, commit, previous, old_image, old_name and perhaps backup
go_back() {
    step=back; remember step
    safe_copy=${backup:-the database was not touched}
    trap 'step=stuck; remember step; docker compose up -d --no-build || true
          say "GOING BACK FAILED. Check if the website works. The backup of just before the update: $safe_copy. When all is well: rm $progress"' EXIT
    git checkout -q "$previous"
    docker tag "$old_image" "$old_name"
    # The database first, because the failed version may have changed its settings
    docker compose up -d --wait --wait-timeout 300 db
    docker compose up --no-start --no-build --no-deps app
    [ -z "${backup:-}" ] || server/restore.sh --yes "$backup"
    start
    trap - EXIT
    rm "$progress"
}

# Can be done again after an interruption, because the backup is there
install() {
    git checkout -q "$commit"
    docker tag "$image:next" "$image"
    if start; then
        rm "$progress"
        say "Version $version is online."
        docker image prune -f > /dev/null
        docker builder prune -f --filter until=720h > /dev/null
    else
        docker compose logs --tail 40 app
        echo "$commit" > "$broken"
        say "Version $version does not work. Going back to the previous one."
        go_back
        say "The previous version runs again. Look at the messages above, fix it, and push a new tag."
        exit 1
    fi
}

finish_interrupted() {
    local step version commit previous old_image old_name backup
    # shellcheck disable=SC1090
    . "$progress"
    case ${step:-unknown} in
        unknown) docker compose up -d --no-build || true
                 say "An update was interrupted, and it is not known where. Check if the website works. When all is well: rm $progress"; exit 1 ;;
        stuck) say "An earlier update to $version went wrong and needs you. Look further up in this log. When all is well: rm $progress"; exit 1 ;;
        backup) say "The update to $version was interrupted before it began. Starting the website again."; go_back ;;
        back) say "Going back from $version was interrupted. Trying again."; go_back ;;
        install) say "The update to $version was interrupted. Going on with it."; install ;;
    esac
}

main() {
    cd "$(dirname "$0")/.."
    exec 9> .git/update.lock
    flock -n 9 || { say "Another update is still busy."; exit 0; }
    [ ! -e "$progress" ] || finish_interrupted

    timeout 120 git fetch -q --force --prune --prune-tags origin || { say "Cannot reach GitHub."; exit 1; }
    local version commit running="" previous repository container old_image old_name backup step
    version=$(git tag -l --sort=-version:refname | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sed -n 1p)
    [ -n "$version" ] || exit 0
    commit=$(git rev-parse "$version^{commit}")
    [ "$(cat "$broken" 2> /dev/null || true)" != "$commit" ] || exit 0
    container=$(docker compose ps -aq app)
    if git merge-base --is-ancestor "$commit" HEAD; then
        running=$(built_from "$container") || exit 0
        [ "$running" != "$commit" ] && git merge-base --is-ancestor "$running" "$commit" 2> /dev/null || exit 0
        say "The files of version $version are here already, but the website still runs an older one."
    elif ! git merge-base --is-ancestor HEAD "$commit"; then
        say "Version $version misses something that is here, so it is not installed."
        exit 1
    fi

    is_signed "$version" || { say "Version $version is not signed with the release key, so it is not installed."; exit 1; }
    git diff --quiet HEAD || { say "Somebody changed files on the server, so version $version has to wait. See: git status"; exit 1; }
    git merge-base --is-ancestor "$commit" origin/main || { say "Version $version is not on main, so it is not installed."; exit 1; }
    repository=$(git remote get-url origin | sed -E 's#^.*github\.com[:/]##; s#\.git$##')
    is_built "$repository" "$commit" || { say "Version $version waits for a successful build on GitHub."; exit 0; }
    [ "$(df --output=avail -k . | tail -1)" -gt 3000000 ] || { say "Less than 3 GB of free disk, so version $version has to wait."; exit 1; }

    say "Updating to version $version"
    # The files here stay as they are until the new version is built
    git archive "$commit" | timeout 1800 docker build -q --pull --label "boardgames.commit=$commit" -t "$image:next" - > /dev/null \
        || { say "Version $version could not be built. The website keeps running, and the next run tries again."; exit 1; }

    # Going back means the files that belong to the old website
    previous=${running:-$(git symbolic-ref -q --short HEAD || git rev-parse HEAD)}
    old_image=$(docker inspect -f '{{.Image}}' "$container")
    old_name=$(docker inspect -f '{{.Config.Image}}' "$container")
    docker tag "$old_image" "$image:previous" \
        || { say "The website does not run on the newest image here. Run 'docker compose up -d' first."; exit 1; }

    # A closed terminal does not stop what follows. After a power cut, the next run goes on.
    trap '' HUP
    step=backup
    rm -f "$progress"
    for name in version commit previous old_image old_name step; do remember "$name"; done
    # On the disk itself, for when the power fails
    sync

    # From here on nobody can change anything, so the backup misses nothing
    docker compose stop app
    if ! server/backup.sh; then
        echo "$commit" > "$broken"
        docker compose start app
        rm "$progress"
        say "The backup failed, so version $version was not installed. After fixing that: rm $broken"
        exit 1
    fi
    backup=$(find "${BACKUP_FOLDER:-$HOME/boardgames-backups}" -name 'boardgames-*.dump' | sort | tail -1)
    step=install
    remember backup
    remember step
    sync
    install
}

# In one piece, because this file itself changes during the update
main "$@"; exit
