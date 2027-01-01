#!/usr/bin/env bash
# Puts each password in a file of its own in secrets/, which only the container that needs it gets to see.
# Passwords that are still in .env move along. Run it again to add what is missing, nothing is overwritten.
# With "bgg" behind it, it asks for the token of BoardGameGeek, also to replace an old one.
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

# Finds the token, also when the whole command from Cloudflare was pasted. Prints nothing when it is damaged.
token_in() {
    local found
    found=$(grep -oE 'eyJ[A-Za-z0-9+/=]+' <<< "$1" | head -1) || return 0
    ! base64 -d <<< "$found" 2> /dev/null | grep -qE '^\{[^{}]*"t":"[^{}]*\}$' || printf '%s' "$found"
}

if [ "${1:-}" = bgg ]; then
    [ -f .env ] || { echo "First make .env, see docs/setup.md"; exit 1; }
    token=""
    while ! grep -qE '^[A-Za-z0-9._~+/=-]{20,200}$' <<< "$token"; do
        token=$(ask "Paste the token from https://boardgamegeek.com/applications, you will not see it")
        # Also when the whole header was pasted
        token=$(sed -E 's/^.*Bearer +//; s/[[:space:]]//g' <<< "$token")
    done
    store BGG_TOKEN "$token"
    sed -i '/^BGG_TOKEN_FILE=/d' .env
    [ -z "$(tail -c 1 .env)" ] || echo >> .env
    echo "BGG_TOKEN_FILE=./secrets/BGG_TOKEN" >> .env
    echo "Now run: docker compose up -d --force-recreate app"
    exit 0
fi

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
    token=$(token_in "$(in_env TUNNEL_TOKEN)")
    while [ -z "$token" ]; do
        token=$(token_in "$(ask "Paste the token of the Cloudflare tunnel, you will not see it")")
        [ -n "$token" ] || echo "That is not a complete token. Copy the text that starts with eyJ again."
    done
    store TUNNEL_TOKEN "$token"
fi
