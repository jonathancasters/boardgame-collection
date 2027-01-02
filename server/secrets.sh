#!/usr/bin/env bash
# Puts each password in a file of its own in secrets/, which only the container that needs it gets to see.
# Passwords that are still in .env move along. Run it again to add what is missing, nothing is overwritten.
# With "bgg" or "deepl" behind it, it asks for the token of BoardGameGeek or the key of DeepL, also to replace an old one.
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
    # shellcheck disable=SC2337 # A token is far too short for that race
    ! base64 -d <<< "$found" 2> /dev/null | grep -qE '^\{[^{}]*"t":"[^{}]*\}$' || printf '%s' "$found"
}

# For what the app can do without. Writes in .env where it is, so the app can find it.
store_extra() {
    local typed=""
    [ -f .env ] || { echo "First make .env, see docs/setup.md"; exit 1; }
    while ! grep -qE "^$3\$" <<< "$typed"; do
        typed=$(ask "Paste the $2, you will not see it")
        # Also when the whole header was pasted
        typed=$(sed -E 's/^.*(Bearer|DeepL-Auth-Key) +//; s/[[:space:]]//g' <<< "$typed")
    done
    store "$1" "$typed"
    sed -i "/^$1_FILE=/d" .env
    [ -z "$(tail -c 1 .env)" ] || echo >> .env
    echo "$1_FILE=./secrets/$1" >> .env
    echo "Now run: docker compose up -d --force-recreate app"
}

case "${1:-}" in
    bgg) store_extra BGG_TOKEN "token from https://boardgamegeek.com/applications" "[A-Za-z0-9._~+/=-]{20,200}"; exit 0 ;;
    deepl) store_extra DEEPL_KEY "key from https://www.deepl.com/your-account/keys" "[A-Za-z0-9-]{20,100}(:[a-z]+)?"; exit 0 ;;
esac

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
