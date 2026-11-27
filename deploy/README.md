# Deployment on the Raspberry Pi

The backend is released by pushing a tag `v*` (e.g. `v1.0.0`). `.github/workflows/release.yml`
then:

1. runs the backend tests on a GitHub runner,
2. publishes `ghcr.io/<owner>/logit-backend:<version>` for `linux/amd64` and `linux/arm64`,
3. deploys it on the Raspberry Pi through a self-hosted runner: it writes `.env` from the GitHub
   environment `production`, starts [compose.yml](compose.yml) and waits until the backend is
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

## GitHub environment `production`

Settings → Environments → New environment `production`.

| Kind | Name | Value |
|------|------|-------|
| Secret | `POSTGRES_PASSWORD` | a long random password |
| Secret | `LOGIT_VIDEOS_SECRET` | a long random string (`openssl rand -base64 32`) |
| Secret | `CLOUDFLARE_TUNNEL_TOKEN` | the tunnel token |
| Secret | `SMTP_USERNAME`, `SMTP_PASSWORD` | the SMTP login |
| Variable | `PUBLIC_BASE_URL` | `https://logit.<domain>` |
| Variable | `MAIL_FROM` | e.g. `no-reply@<domain>` (a sender verified by the SMTP provider) |
| Variable | `SMTP_HOST`, `SMTP_PORT` | the SMTP server, port 587 with STARTTLS |
| Variable (optional) | `LEGAL_VERSION`, `APPLE_APP_ID`, `ANDROID_PACKAGE_NAME`, `ANDROID_CERT_SHA256` | as in `.env.example` |

`POSTGRES_PASSWORD` is used when the database volume is created; changing it later needs the
password changed in PostgreSQL too.

## Release

```bash
git tag v1.0.0
git push origin v1.0.0
```

The run is visible in GitHub → Actions → Release backend. The mobile apps reach the backend at
`PUBLIC_BASE_URL`: `-Plogit.apiBaseUrl=https://logit.<domain>` for Android and `API_BASE_URL` in
`mobile/iosApp/Configuration/Config.xcconfig` for iOS (README, Physical devices).

## Operations

```bash
cd ~/actions-runner/_work/logit-deploy   # the deployment folder of the runner
docker compose ps
docker compose logs -f backend
docker compose exec postgres pg_dump -U logit logit > logit-$(date +%F).sql   # backup
```
