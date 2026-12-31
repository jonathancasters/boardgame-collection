#!/usr/bin/env bash
# Run this on the new Debian machine. It installs Docker from Docker's own source, and keeps Debian and Docker up to date by itself.
# Running it again does no harm.
set -euo pipefail

. /etc/os-release
[ "$ID" = debian ] || { echo "This is only for Debian." >&2; exit 1; }

echo "Waiting until the first start is finished..."
cloud-init status --wait > /dev/null 2>&1 || true

sudo timedatectl set-timezone "${TIMEZONE:-Europe/Brussels}"
# Every container that starts would otherwise fill the console with messages
echo "kernel.printk = 3 4 1 3" | sudo tee /etc/sysctl.d/90-quiet-console.conf > /dev/null
sudo sysctl -q --system
sudo apt-get update
sudo apt-get install -y ca-certificates curl cron unattended-upgrades
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/debian/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
sudo tee /etc/apt/sources.list.d/docker.sources > /dev/null <<EOF
Types: deb
URIs: https://download.docker.com/linux/debian
Suites: $VERSION_CODENAME
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
# Debian only keeps its own packages up to date by itself. This adds Docker, and restarts at night when an update asks for it.
sudo tee /etc/apt/apt.conf.d/52boardgames > /dev/null <<'EOF'
Unattended-Upgrade::Origins-Pattern:: "origin=Docker,codename=${distro_codename}";
Unattended-Upgrade::Automatic-Reboot "true";
Unattended-Upgrade::Automatic-Reboot-Time "05:00";
EOF
sudo usermod -aG docker "$USER"
echo "Docker is ready. Sign out with 'exit' and sign in again before you use it."
