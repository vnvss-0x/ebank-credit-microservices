# E-Bank Crédit

Submit credit requests from Angular or Telegram. Advisors review both channels in one dashboard and record a final decision. Clients receive a notification and advisors can consult the audit history.

## Live demo

https://github.com/user-attachments/assets/479b23fd-74f6-469d-8c59-a678e1ef7888

[Download the 2:36 demo](docs/demo/ebank-credit-demo.webm?raw=true) · [Browse all nine screenshots](docs/demo/screenshots/README.md)

| Angular submission | Telegram confirmation |
| --- | --- |
| ![Credit request reference in Angular](docs/demo/screenshots/01-angular-reference.png) | ![Confirmed Telegram request with its reference](docs/demo/screenshots/02-telegram-reference.png) |

| Advisor dashboard | Kafka replay |
| --- | --- |
| ![Advisor dashboard after recording a decision](docs/demo/screenshots/04-advisor-decision.png) | ![One notification after replaying a decision](docs/demo/screenshots/08-kafka-zero-duplicates.png) |

## How it works

![Angular and Telegram submission, advisor decision, and Kafka notification and audit flow](docs/diagrams/credit-flow.svg)

- A request starts **Pending** after confirmation. Cancelling a Telegram draft creates no request.
- Keycloak separates client and advisor access. A client can see only their own requests.
- Advisors can filter the queue by submission date. Kafka delivers decisions to notifications and audit, with duplicate events ignored.

[Architecture diagram](docs/diagrams/architecture.svg) · [API, Kafka configuration, and verification scenarios](docs/technical-reference.md)

## Run locally

Requires **JDK 21**, Maven 3.9+, Docker Compose v2, **Node.js 24.15+** on the Node 24 release line, and PowerShell (`pwsh` on macOS or Linux).

Start the backend from the repository root.

```powershell
./scripts/setup.ps1
./scripts/start.ps1
```

Start Angular in a second terminal.

```sh
cd front-end
npm ci
npm start
```

Open [localhost:4200](http://localhost:4200). Setup generates passwords in your local `.env`.

| Demo login | Role | Password variable |
| --- | --- | --- |
| `credit-client` | Client | `DEMO_CLIENT_PASSWORD` |
| `second-client` | Second client | `DEMO_SECOND_CLIENT_PASSWORD` |
| `credit-advisor` | Advisor | `DEMO_ADVISOR_PASSWORD` |

For Telegram, add `TELEGRAM_BOT_TOKEN` and `TELEGRAM_BOT_USERNAME` to `.env` before starting the backend. Sign in as a client, generate a pairing code in the **Telegram** tab, then send `/credit` to your bot.

Stop Angular with Ctrl+C and the backend with `./scripts/stop.ps1 -IncludeInfrastructure`.

[GitHub Actions](https://github.com/vnvss-0x/ebank-credit-microservices/actions) runs the backend tests, frontend build, and Compose validation.
