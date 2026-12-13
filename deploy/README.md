# Deployment on the Raspberry Pi

The backend is released by pushing a tag `v*` (e.g. `v1.0.0`). `.github/workflows/release.yml`
then:

1. runs the backend tests on a GitHub runner,
2. publishes `ghcr.io/<owner>/logit-backend:<version>` for `linux/amd64` and `linux/arm64`,
3. deploys it on the Raspberry Pi through a self-hosted runner: it writes `.env` from the GitHub
   environment `prod`, starts [compose.yml](compose.yml) and waits until the backend is
   healthy; a release that does not become healthy is rolled back to the previous version.

```text
Internet ─ HTTPS ─ Cloudflare ─ tunnel ─ cloudflared ─ HTTP ─ Caddy ─ backend ─ PostgreSQL
                                          (all four in Docker on the Raspberry Pi)
```

The database and the uploaded videos live in the Docker volumes `logit_postgres-data` and
`logit_videos` and survive new releases.

## Cloudflare

1. Add the domain to Cloudflare (free plan).
2. Zero Trust → Networks → Tunnels → Create a tunnel (Cloudflared). Copy the tunnel token; do not
   install the connector, it runs in [compose.yml](compose.yml). If the wizard waits for a
   connector, open the tunnel from the list and add the route there.
3. Add a published application route: the hostname (e.g. `logit.<domain>`) → `http://caddy:80`.
4. Domain → SSL/TLS → Edge Certificates → Always Use HTTPS on; Security → Bots → Bot Fight Mode
   off (it would block requests of the mobile app).

Cloudflare's free plan accepts request bodies up to 100 MB, which covers the exercise videos.

## Raspberry Pi (64-bit OS, `uname -m` = `aarch64`)

1. Docker: `curl -fsSL https://get.docker.com | sh`, then `sudo usermod -aG docker $USER` and log
   in again.
2. Self-hosted runner: GitHub → repository Settings → Actions → Runners → New self-hosted runner →
   Linux, ARM64. Run the commands shown there; when `config.sh` asks for labels, add `logit-rpi`.
   Install it as a service: `sudo ./svc.sh install && sudo ./svc.sh start`. The runner's user must
   be in the `docker` group.
3. Stop any cloudflared started by hand for the tunnel; two connectors would split the traffic.

## GitHub environment `prod`

Settings → Environments → New environment `prod`.

| Kind | Name | Value |
|------|------|-------|
| Secret | `POSTGRES_PASSWORD` | a long random password |
| Secret | `LOGIT_VIDEOS_SECRET` | a long random string (`openssl rand -base64 32`) |
| Secret | `CLOUDFLARE_TUNNEL_TOKEN` | the tunnel token |
| Secret | `SMTP_USERNAME`, `SMTP_PASSWORD` | the SMTP login |
| Variable | `PUBLIC_BASE_URL` | `https://logit.<domain>` |
| Variable | `MAIL_FROM` | e.g. `no-reply@<domain>` (a sender verified by the SMTP provider) |
| Variable | `SMTP_HOST`, `SMTP_PORT` | the SMTP server of Resend (`smtp.resend.com`), port 587 with STARTTLS; the Privacy Policy names Resend as the email provider |
| Variable | `LEGAL_CONTROLLER`, `LEGAL_CONTACT_EMAIL` | the controller named in the Privacy Policy and the email for privacy requests |
| Secret | `ANDROID_KEYSTORE_BASE64` | the signing key of the Android app, Base64-encoded (see Android app) |
| Secret | `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | the passwords and the alias of that key |
| Variable | `ANDROID_PACKAGE_NAME`, `ANDROID_CERT_SHA256` | `com.logit.app` and the SHA-256 fingerprint of the signing key, so that links from emails open the app (`/.well-known/assetlinks.json`) |
| Variable (optional) | `LEGAL_VERSION`, `APPLE_APP_ID` | as in `.env.example` |

## Android app

The release builds the Android APK for `PUBLIC_BASE_URL` and signs it with one permanent key, so
that a new version installs over the previous one. Create the key once and keep a backup of
`logit-release.jks` and its passwords outside GitHub; without the key, a new version cannot be
installed over an installed one.

```bash
keytool -genkeypair -keystore logit-release.jks -alias logit -keyalg RSA -keysize 4096 \
  -validity 10000 -dname "CN=LogIt"
base64 -i logit-release.jks | pbcopy        # value of ANDROID_KEYSTORE_BASE64
keytool -list -v -keystore logit-release.jks -alias logit | grep SHA256   # ANDROID_CERT_SHA256
```

The APK is attached to the GitHub release of the tag as `LogIt-v<version>.apk`; its version name
is the tag without `v`. Install it on a phone by opening the file and allowing installation from
that source, or over USB with `adb install -r LogIt-v<version>.apk`.

## Release

```bash
git tag v1.0.0
git push origin v1.0.0
```

The run is visible in GitHub → Actions → Release. It deploys the backend and attaches the Android
APK to the release (Android app). For other builds, the mobile apps reach the backend at
`PUBLIC_BASE_URL` through `-Plogit.apiBaseUrl=https://logit.<domain>` for Android and
`API_BASE_URL` in `mobile/iosApp/Configuration/Config.xcconfig` for iOS (README, Physical devices).

## Database access

PostgreSQL listens on `127.0.0.1:5432` of the Raspberry Pi only. A database client connects through
an SSH tunnel to the Raspberry Pi (in IntelliJ IDEA: Data Source → PostgreSQL → SSH/SSL → Use SSH
tunnel), then to `localhost:5432`, database `logit`, user `logit`. The database holds personal and
health data; a read-only connection is recommended.

`POSTGRES_PASSWORD` is set only when the database volume is created. To change it later, set the
new password in the database first (`docker exec -it logit-postgres-1 psql -U logit -d logit`, then
`\password logit`), then update the secret and deploy again.

## Operations

```bash
cd ~/actions-runner/_work/logit-deploy   # the deployment folder of the runner
docker compose ps
docker compose logs -f backend
docker compose exec postgres pg_dump -U logit logit > logit-$(date +%F).sql   # backup
```
