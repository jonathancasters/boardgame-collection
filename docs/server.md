# Put it on the server

The app runs in Docker on its own Linux VM on Proxmox. Cloudflare Tunnel makes it reachable, so no port is opened on the router.

## 1. The VM

In Proxmox, make a VM with Debian 13: 2 cores, 4 GB memory, 32 GB disk, and "Start at boot" on. Then install [Docker Engine](https://docs.docker.com/engine/install/debian/) and git, allow yourself to use Docker, and set the clock to Belgian time so backups run at the right hour:

```bash
sudo usermod -aG docker $USER    # log out and in again after this
sudo timedatectl set-timezone Europe/Brussels
```

## 2. The tunnel

This needs the domain to be active at Cloudflare.

1. In the Cloudflare dashboard, go to **Networking > Tunnels** and create a tunnel named `home`.
2. Choose **Docker** and copy only the token, the long text that starts with `eyJ`.
3. On the tunnel's **Routes** tab, add a **Published application**: subdomain `games`, domain `jonathancasters.be`, service URL `http://app:8080`.
4. For the domain, turn on **SSL/TLS > Edge Certificates > Always Use HTTPS**. Without it, someone who types the address by hand cannot sign in.

Whoever has the token can take over the address. Step 3 asks for it, keep it nowhere else.

## 3. The app

```bash
git clone https://github.com/jonathancasters/boardgame-collection.git
cd boardgame-collection
cp .env.example .env && chmod 600 .env
```

Fill in `.env`. On the server these also matter:

```bash
PUBLIC_URL=https://games.jonathancasters.be
COMPOSE_FILE=compose.yaml:compose.server.yaml
```

Then run `server/secrets.sh`. It makes a password for the database, and asks for your login password and the token of the tunnel. Choose another login password than on your laptop.

Start it with `docker compose up -d --build`, and open <https://games.jonathancasters.be> on a phone that is not on your Wi-Fi.

## 4. Backups

`server/backup.sh` makes a dump, restores it into a scratch database to prove that it works, and keeps 30 days in `~/boardgames-backups`. Run it once by hand, then every night with `crontab -e`:

```
15 3 * * * $HOME/boardgame-collection/server/backup.sh >> $HOME/backup.log 2>&1
```

A backup on the same machine does not survive a broken disk, so copy the folder elsewhere. Two ways:

- **From the laptop**, into a folder that Proton Drive syncs: `scp "you@<address of the VM>:boardgames-backups/*" <folder>`, as a scheduled task in Windows. This needs an SSH key without a password prompt, and a fixed address for the VM.
- **From the server**, every night: set up any [rclone](https://rclone.org) storage and put `BACKUP_REMOTE=name:folder` in front of the script in the crontab. rclone's support for Proton Drive is unreliable, so choose another storage for this.

A failed backup does not warn you, so look at the date of the newest copy now and then.

A backup holds the invite links of your friends, so treat it like a password.

To go back to a backup: `server/restore.sh <file>`. Try this once before you invite people. It keeps the old data as a second database, and tells you its name. Remove that when all is well: `docker compose exec db dropdb -U boardgames <name>`.

## Update

```bash
server/backup.sh && git pull && docker compose up -d --build
```

The tunnel updates with `docker compose pull tunnel && docker compose up -d`.
