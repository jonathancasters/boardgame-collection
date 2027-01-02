# Run your own

This app is made for one collection, with one owner and invited friends. You can run your own copy for your own shelf. It takes an evening if you have used a terminal before.

## Try it first

On any computer with [Docker](https://docs.docker.com/get-started/get-docker/) and Git, also a laptop:

```bash
git clone https://github.com/jonathancasters/boardgame-collection.git
cd boardgame-collection
cp .env.example .env
```

Fill in your names in `.env`, then:

```bash
server/secrets.sh               # makes a database password, and asks for the password you sign in with
docker compose up -d --build    # takes several minutes the first time
```

Open <http://localhost:8080> and choose "I'm the owner". Only that computer can open it. Friends need it online.

## What you need to put it online

| | |
|---|---|
| A computer that is always on | A small PC, a virtual machine or a rented server with Linux. 2 processor cores, 4 GB memory and 20 GB of free disk are plenty |
| Docker Engine with Compose, and Git | On Debian, `server/install-docker.sh` installs Docker from its own source, and turns on automatic security updates with a restart at 5:00 when needed. It sets the clock to Belgian time. For another: `TIMEZONE=Europe/Paris server/install-docker.sh` |
| A name on the internet | A domain or subdomain that will stay yours: it is printed in the QR codes on your boxes |
| HTTPS in front of the app | A reverse proxy or a tunnel service that you trust and that takes care of the certificate. The app itself only speaks plain HTTP |
| A second place for backups | Another disk, or online storage |

Choose a way to put it online that you understand. If you open a port on the router at home, everybody can reach what is behind it. Opening nothing and using a tunnel is safer for most people.

## Put it online

1. **Get the app** on the server, as above. In `.env`, set the public address:

   ```bash
   PUBLIC_URL=https://games.example.com
   ```

   With `https://` here, the app only sends its sign-in cookie over HTTPS.

2. **Tell the app about your proxy**, in a file `compose.override.yaml` that Docker Compose reads by itself and Git ignores:

   ```yaml
   services:
     app:
       environment:
         BEHIND_PROXY: "true"
         VISITOR_HEADER: X-Real-IP
   ```

   `VISITOR_HEADER` is the header in which your proxy puts the address of the visitor. The app uses it to stop someone who keeps guessing your password. The proxy must **replace** that header, not pass on what a visitor sent, otherwise a visitor can pretend to be somebody else each time. Without the right header, all visitors count as one, and five wrong passwords from a stranger keep you out as well.

3. **Point the proxy** at `http://127.0.0.1:8080`. The app listens only there, so nobody can go around the proxy. A proxy in a container of its own can join the network `web` of this project and use `http://app:8080`.

4. **Start it** with `docker compose up -d --build`, and open your address on a phone that is not on your Wi-Fi.

## BoardGameGeek

With a token of BoardGameGeek, the app fills in games for you and shows their covers. Without one, everything else works.

1. [Register your application](https://boardgamegeek.com/applications) as non-commercial. Approval takes some days.
2. When it is approved, click **Tokens** next to it on that same page.
3. On the server, in the folder of the app:

   ```bash
   server/secrets.sh bgg                              # asks for the token, without showing it
   docker compose up -d --force-recreate app
   ```

The token is a file in the folder `secrets` that only the app can read, and the app sends it only to boardgamegeek.com. Did it leak? Replace it on the page with your tokens, and do step 3 again.

## English translations

With a key of DeepL, friends who use the app in English read your descriptions and everybody's comments in English. Without one, they read what was written.

1. [Make an account](https://www.deepl.com/en/pro#developer) for the DeepL API, with the free plan. It translates a limited number of characters in total, which is plenty for short texts. See the page for what it is now.
2. Copy the key from [your account](https://www.deepl.com/your-account/keys).
3. On the server, in the folder of the app:

   ```bash
   server/secrets.sh deepl                            # asks for the key, without showing it
   docker compose up -d --force-recreate app
   ```

The app sends DeepL the text and the name of the game, and not who wrote it. Only its paid plans [promise](https://developers.deepl.com/docs/getting-started/about) not to store texts. In the app, the note under **Privacy** tells your friends about it.

## Keep it safe

- Choose a long password that you use nowhere else, and keep it in a password manager.
- Turn on two-factor authentication for every account that can change where your address leads or what your server runs: your domain, your DNS, your proxy or tunnel service, GitHub, and the mail address behind them.
- Give the app a machine of its own, and do not let that machine reach the rest of your home network. If somebody ever breaks into the app, that is where it ends.
- Never publish `.env`, the folder `secrets`, a backup or an invite link. A backup holds the invite links of your friends, and what is needed to send them notifications. When one leaks, replace the links, and empty the tables `push_sender` and `notified_devices`.
- Install updates of the system, Docker and the app. An app that nobody updates is the one that gets broken into.
- Do not tell the world how your home is set up. Nobody needs to know it to play a game with you.

## Backups

`server/backup.sh` makes a dump, restores it into a scratch database to prove that it works, and keeps 30 days in `~/boardgames-backups`. Run it once by hand, and then every night:

```bash
(crontab -l 2>/dev/null; echo '15 3 * * * $HOME/boardgame-collection/server/backup.sh >> $HOME/backup.log 2>&1') | crontab -
```

A backup on the same disk does not survive a broken disk. Copy the folder somewhere else, or set up any [rclone](https://rclone.org) storage and put `BACKUP_REMOTE=name:folder` in front of the script in the crontab. A failed backup does not warn you, so look at the date of the newest copy now and then.

To go back to a backup: `server/restore.sh <file>`. Try this once before you invite people. It keeps the old data as a second database, and tells you its name. Remove that when all is well: `docker compose exec db dropdb -U boardgames <name>`.

## Update

The server can follow the version tags on GitHub by itself. Turn that on once, on the server. The first line brings the running website and its files to the same version:

```bash
cd ~/boardgame-collection && git switch main && server/backup.sh && git pull && docker compose up -d --build --wait
(crontab -l 2>/dev/null; echo '*/10 * * * * $HOME/boardgame-collection/server/update.sh >> $HOME/update.log 2>&1') | crontab -
```

From then on, a new version is a tag with three numbers on `main`, higher than the last one:

```bash
git switch main && git pull && git tag -a 1.1.0 -m "Version 1.1.0" && git push origin 1.1.0
```

Within ten minutes after the build on GitHub succeeds, `server/update.sh` builds that version while the website keeps running. Then it stops the app, makes a backup and starts the new version. The website is away for a minute or so. When the new version does not become healthy, the old version and that backup come back, and the server leaves that tag alone. After a power cut in the middle, the next run goes on where it stopped.

Were the files pulled by hand, without building them? Then it notices that the website still runs an older version, and builds the new one.

To see what happened: `tail ~/update.log`. To update right now: `server/update.sh`. To give a version that did not work a second chance: `rm .git/broken-version`.

Whoever can push a tag decides what runs on the server, so protect the GitHub account with two-factor authentication. Better still, let the server only accept tags that you signed. Then somebody who steals your GitHub account still cannot install anything. On your own computer, in the repository, with a passphrase when it asks for one:

```bash
ssh-keygen -t ed25519 -f ~/.ssh/boardgames-release -C release
git config gpg.format ssh && git config user.signingkey ~/.ssh/boardgames-release.pub && git config tag.gpgSign true
echo "release $(cat ~/.ssh/boardgames-release.pub)"
```

Put the line that the last command shows in `~/.config/boardgames-release-signers` on the server. From then on it refuses every tag without your signature. Try it once with a tag that you did not sign (`git tag -a --no-sign`), because a typing mistake in the name of that file means that nothing is checked.

The database, Java and the Linux in the containers need updates as well, also when the app does not change. `server/refresh.sh` makes a backup and gets them. Every Monday night:

```bash
(crontab -l 2>/dev/null; echo '40 3 * * 1 $HOME/boardgame-collection/server/refresh.sh >> $HOME/update.log 2>&1') | crontab -
```

## Make it yours

- **Your fork.** The server follows the tags of the copy it was cloned from. To decide yourself what runs, fork the repository and clone your fork. Keep the fork public and turn on **Actions** in it, because the server only installs a version that GitHub built.
- **Your face.** The guide in the tour is the owner. Replace the pictures in `src/main/resources/static/img/owner`, with the same names and sizes.
- **Your words.** All texts, the name of the app included, are in [`messages_nl.properties`](../src/main/resources/messages_nl.properties) and [`messages.properties`](../src/main/resources/messages.properties).
- **Your labels.** What games are good for. Change them in the app, in the menu behind your picture.
- **The first day that counts.** `PLAYS_COUNT_FROM` in `.env` decides from which day plays are logged.
