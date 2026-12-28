#!/usr/bin/env bash
# Prepares a new server and starts the site. Running it again is safe and keeps the passwords.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
umask 077
export HOME=/root

# Passwords are made here, so they exist only on this server.
if [[ ! -f /etc/my-blog/secrets ]]; then
  {
    for name in POSTGRES IDENTITY_DB CONTENT_DB ENGAGEMENT_DB ADMIN; do
      echo "${name}_PASSWORD=$(openssl rand -hex 16)"
    done
    echo "JWT_PRIVATE_KEY=\"$(openssl genpkey -quiet -algorithm RSA -pkeyopt rsa_keygen_bits:2048 | awk '{printf "%s\\n", $0}')\""
  } >/etc/my-blog/secrets.new
  mv /etc/my-blog/secrets.new /etc/my-blog/secrets
fi

install -m 755 "$here/my-blog" /usr/local/bin/my-blog
install -m 644 "$here"/my-blog-backup.{service,timer} /etc/systemd/system/

# Security updates install by themselves. Some need a restart, which happens at night.
echo 'Unattended-Upgrade::Automatic-Reboot "true"; Unattended-Upgrade::Automatic-Reboot-Time "08:00";' \
  >/etc/apt/apt.conf.d/60my-blog
chmod 644 /etc/apt/apt.conf.d/60my-blog

systemctl daemon-reload
systemctl enable --now docker my-blog-backup.timer
my-blog deploy
