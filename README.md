# My Blog

The personal site and blog of Swapan Bhowmik, for [www.swapanbhowmik.com](https://www.swapanbhowmik.com).

Visitors read posts, comment and send messages. The owner writes, publishes and moderates at `/admin`.

## Run it on your computer

You need only Docker.

```sh
scripts/run-local.sh
```

Open http://localhost:8080. Sign in at http://localhost:8080/admin with `swapan` and `local-only-password`. The local site starts with three example posts, which are never added to the live site.

To stop it, run `docker compose down`. Add `--volumes` to delete its data as well.

## How it fits together

```
browser ── Caddy (HTTPS, React files)
             ├── /api/identity    identity-service    ── database "identity"
             ├── /api/content     content-service     ── database "content"
             └── /api/engagement  engagement-service  ── database "engagement"
```

| Folder | Contents |
| --- | --- |
| `frontend` | React and TypeScript site |
| `backend` | Three Spring Boot services, and `platform`, the security and error code they share |
| `edge` | Caddy settings |
| `tests` | Acceptance, end-to-end and performance tests |
| `infra` | The Oracle Cloud server and what runs on it, and the job that creates the databases |
| `jenkins` | Jenkins with everything the pipeline needs |

- The identity service signs the owner in and sets a signed session cookie that scripts cannot read. The other services check the cookie with the identity service's public key.
- Before it accepts a comment, the engagement service asks the content service whether the post is published. If the content service is down, only commenting stops.
- A post keeps its address when its title changes.

## Tests

These need Java 25, Maven and Node 22. `scripts/build.sh` builds with them instead of Docker.

| Kind | Command | Needs the site running |
| --- | --- | --- |
| Component, services | `mvn -f backend/pom.xml verify` | No, but it needs Docker |
| Component, front end | `npm --prefix frontend test` | No |
| Acceptance | `mvn -f tests/acceptance/pom.xml test` | Yes |
| End-to-end | `cd tests/e2e && npm ci && npx playwright install chromium && npx playwright test` | Yes |
| Performance | `k6 run tests/performance/public-api.js` | Yes |
| Server plan | `cd infra/oracle && tofu init -backend=false && tofu test` | No |

Start the site with `MAX_SUBMISSIONS=1000` before you run the acceptance and end-to-end tests several times. Otherwise the limit on comments and messages stops them. Do not run them against the live site, because they add and remove posts.

Each test names the acceptance criterion it checks, such as `AC-04`. The full list is in [docs/ACCEPTANCE-CRITERIA.md](docs/ACCEPTANCE-CRITERIA.md).

## Put it online

The live site runs on one free Oracle Cloud server. Follow [docs/GO-LIVE.md](docs/GO-LIVE.md).

The `aws-hosting` branch keeps the earlier AWS version, which costs about $33 a month.
