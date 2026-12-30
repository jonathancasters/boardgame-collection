#!/usr/bin/env bash
# Run this in the shell of Proxmox. It makes a small Debian 13 machine that starts together with the server.
set -euo pipefail

image=debian-13-genericcloud-amd64.qcow2
source=https://cloud.debian.org/images/cloud/trixie/latest

command -v qm > /dev/null || { echo "Run this in the shell of Proxmox, not in a VM." >&2; exit 1; }
storage=$(pvesm status --content images | awk 'NR > 1 && $3 == "active" { print $1 }' | grep -x local-lvm || pvesm status --content images | awk 'NR > 1 && $3 == "active" { print $1; exit }')
[ -n "$storage" ] || { echo "Proxmox has no storage for the disks of VMs." >&2; exit 1; }
id=$(pvesh get /cluster/nextid | tr -d '"')

read -rp "User name for the new machine: " user
[[ "$user" =~ ^[a-z][a-z0-9-]*$ ]] || { echo "Use small letters, digits and dashes." >&2; exit 1; }
echo "Choose a password. You use it to sign in to this machine and for sudo."
password=$(openssl passwd -6)

folder=$(mktemp -d)
trap 'rm -rf "$folder"' EXIT
cd "$folder"
wget -q --show-progress "$source/$image"
wget -qO- "$source/SHA512SUMS" | grep " $image\$" | sha512sum --check

qm create "$id" --name games --ostype l26 --cpu host --cores 2 --memory 4096 --onboot 1 \
    --net0 virtio,bridge=vmbr0 --scsihw virtio-scsi-single --serial0 socket --vga serial0 \
    --scsi0 "$storage:0,import-from=$folder/$image,discard=on,ssd=1" \
    --ide2 "$storage:cloudinit" --boot order=scsi0 \
    --ciuser "$user" --cipassword "$password" --ipconfig0 ip=dhcp
qm disk resize "$id" scsi0 32G
qm start "$id"
echo "VM $id is starting. Open its console in Proxmox and sign in as $user."
