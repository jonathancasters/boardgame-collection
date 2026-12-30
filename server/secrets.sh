#!/usr/bin/env bash
# Puts each password in a file of its own in secrets/, which only the container that needs it gets to see.
# Passwords that are still in .env move along. Run it again to add what is missing, nothing is overwritten.
set -euo pipefail
cd "$(dirname "$0")/.."

# The app reads the files as another user, so the closed folder is what keeps others on this computer out
mkdir -p secrets
chmod 700 secrets

in_env() { [ ! -f .env ] || sed -n "s/^$1=//p" .env | tail -1 | tr -d '\r' | sed -E "s/^'(.*)'\$/\1/; s/^\"(.*)\"\$/\1/"; }

store() {
    printf '%s' "$2" > "secrets/$1"
    chmod 644 "secrets/$1"
    [ ! -f .env ] || sed -i "/^$1=/d" .env
    echo "secrets/$1 is ready."
}

ask() {
    local typed
    read -rsp "$1: " typed < /dev/tty
    echo > /dev/tty
    printf '%s' "$typed"
}

if [ ! -s secrets/DB_PASSWORD ]; then
    old=$(in_env DB_PASSWORD)
    store DB_PASSWORD "${old:-$(od -An -tx1 -N24 /dev/urandom | tr -d ' \n')}"
fi

if [ ! -s secrets/OWNER_PASSWORD ]; then
    new=$(in_env OWNER_PASSWORD)
    while [ "${#new}" -lt 14 ]; do new=$(ask "Choose the password you sign in with, at least 14 characters"); done
    store OWNER_PASSWORD "$new"
fi

if grep -qs '^COMPOSE_FILE=.*server' .env && [ ! -s secrets/TUNNEL_TOKEN ]; then
    token=$(in_env TUNNEL_TOKEN)
    while [ -z "$token" ]; do token=$(ask "Paste the token of the Cloudflare tunnel"); done
    store TUNNEL_TOKEN "$token"
fi
