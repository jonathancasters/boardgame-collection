# Put it on the server

The app runs in Docker on its own Linux VM on Proxmox. Cloudflare Tunnel makes it reachable, so no port is opened on the router.

## 1. The VM

In Proxmox, click your server on the left, open **Shell**, and paste this line:

```bash
wget -qO create-vm.sh https://raw.githubusercontent.com/jonathancasters/boardgame-collection/main/server/create-vm.sh && bash create-vm.sh
```

It asks for a user name and a password, and makes a VM named `games` with Debian 13: 2 cores, 4 GB memory, 32 GB disk, started together with the server. It gets an address from the router. That address may change, because the tunnel finds its own way out.

Open the **Console** of that VM and sign in. The first start takes a minute or two. Then:

```bash
sudo apt-get update && sudo apt-get install -y git && git clone https://github.com/jonathancasters/boardgame-collection.git && boardgame-collection/server/install-docker.sh
```

This installs Docker, sets the clock to Belgian time so backups run at the right hour, and lets Debian install its security updates by itself. When it is ready, type `exit` and sign in again, or Docker refuses you.

## 2. The tunnel

This needs the domain to be active at Cloudflare.

1. In the Cloudflare dashboard, go to **Networking > Tunnels** and create a tunnel named `home`.
2. Choose **Docker** and copy only the token, the long text that starts with `eyJ`.
3. On the tunnel's **Routes** tab, add a **Published application**: subdomain `games`, domain `jonathancasters.be`, service URL `http://app:8080`.
4. For the domain, turn on **SSL/TLS > Edge Certificates > Always Use HTTPS**. Without it, someone who types the address by hand cannot sign in.

Whoever has the token can take over the address. Step 3 asks for it, keep it nowhere else.

## 3. The app

In the console of the VM, with your own names:

```bash
cd ~/boardgame-collection
cat > .env <<EOF
OWNER_USERNAME=jonathan
OWNER_NAME=Jonathan Casters
PUBLIC_URL=https://games.jonathancasters.be
PLAYS_COUNT_FROM=2027-01-01
COMPOSE_FILE=compose.yaml:compose.server.yaml
EOF
chmod 600 .env
```

Then run `server/secrets.sh`. It makes a password for the database, and asks for your login password and the token of the tunnel. Choose another login password than on your laptop.

Start it with `docker compose up -d --build`, and open <https://games.jonathancasters.be> on a phone that is not on your Wi-Fi.

## 4. Backups

`server/backup.sh` makes a dump, restores it into a scratch database to prove that it works, and keeps 30 days in `~/boardgames-backups`. Run it once by hand, then every night with `crontab -e`:

```
15 3 * * * $HOME/boardgame-collection/server/backup.sh >> $HOME/backup.log 2>&1
```

A backup on the same machine does not survive a broken disk, so copy the folder elsewhere. Two ways:

- **From the laptop**, into a folder that Proton Drive syncs: `scp "you@<address of the VM>:boardgames-backups/*" <folder>`, as a scheduled task in Windows. This needs the SSH key of the laptop in `~/.ssh/authorized_keys` on the VM, and a fixed address for the VM in the router.
- **From the server**, every night: set up any [rclone](https://rclone.org) storage and put `BACKUP_REMOTE=name:folder` in front of the script in the crontab. rclone's support for Proton Drive is unreliable, so choose another storage for this.

A failed backup does not warn you, so look at the date of the newest copy now and then.

A backup holds the invite links of your friends, so treat it like a password.

To go back to a backup: `server/restore.sh <file>`. Try this once before you invite people. It keeps the old data as a second database, and tells you its name. Remove that when all is well: `docker compose exec db dropdb -U boardgames <name>`.

## Update

The server can follow the version tags on GitHub by itself. Turn that on once, in the console of the VM. The first line brings the running website and its files to the same version:

```bash
cd ~/boardgame-collection && git switch main && git pull && docker compose up -d --build --wait
(crontab -l 2>/dev/null; echo '*/10 * * * * $HOME/boardgame-collection/server/update.sh >> $HOME/update.log 2>&1') | crontab -
```

From then on, a new version is a tag with three numbers on `main`, higher than the last one:

```bash
git switch main && git pull && git tag -a 1.1.0 -m "Version 1.1.0" && git push origin 1.1.0
```

Within ten minutes after the build on GitHub succeeds, `server/update.sh` builds that version while the website keeps running. Then it stops the app, makes a backup and starts the new version. The website is away for a minute or so. When the new version does not become healthy, the old version and that backup come back, and the server leaves that tag alone. After a power cut in the middle, the next run goes on where it stopped.

To see what happened: `tail ~/update.log`. To update right now: `server/update.sh`. To give a version that did not work a second chance: `rm .git/broken-version`.

Whoever can push a tag decides what runs on the server, so protect the GitHub account with two-factor authentication.

The tunnel updates with `docker compose pull tunnel && docker compose up -d`.
