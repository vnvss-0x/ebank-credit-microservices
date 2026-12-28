# E-Bank Crédit

E-Bank Crédit is a distributed credit-request system for Anass Makhlouk. Clients use Angular or a linked Telegram account to submit a request. Advisors review both channels in one dashboard and decide with a reason. The credit service records the first decision and delivers it to the notification and audit services through Kafka.

## Web workspaces

Clients can review their balances, submit a request in three steps, follow its status, and link Telegram. Advisors can filter the request table by submission date, review a dossier in a side drawer, and search the audit journal by reference. The Angular frontend uses Angular Material, Angular CDK, and Material Icons.

## Demo video

https://github.com/user-attachments/assets/479b23fd-74f6-469d-8c59-a678e1ef7888

[Download the 2:36 demo (WebM)](docs/demo/ebank-credit-demo.webm?raw=true)

The recording shows live Angular and Telegram submissions, a cancelled Telegram draft, advisor decisions, role checks, notification deduplication after Kafka replay, and the audit journal. The notification service stays online throughout.

## Demo screenshots

[View all nine screenshots](docs/demo/screenshots/README.md), including the advisor decision, access checks, Kafka replay, and audit history.

![Angular credit application with its submitted request reference](docs/demo/screenshots/01-angular-reference.png)

## Architecture

| Component | Responsibility | Local port |
| --- | --- | --- |
| Angular | Client accounts, credit review, notifications, Telegram linking, advisor dashboard and audit | 4200 |
| Keycloak | OIDC sessions, realm roles and the Telegram service account | 8190 |
| `discovery-service` | Eureka service registry | 19061 |
| `config-service` | Spring Cloud Config backed by `config-repo/` | 19088 |
| `gateway-service` | Routes browser APIs to Eureka services | 19080 |
| `customer-service` | Customer profiles associated with Keycloak subjects | 19081 |
| `account-service` | Bank accounts and customer lookups through Eureka | 19082 |
| `credit-service` | Submissions, decision rules, statistics, pairing, MCP and Kafka outbox | 19083 |
| `notification-service` | Stores one client notification per decision event | 19084 |
| `audit-service` | Records both event types and exposes history to advisors | 19085 |
| `telegram-bot-service` | Telegram polling, confirmation, MCP client and optional Groq help | 19086 |
| `ebank-common` | Shared JWT authorization and credit event contracts | — |
| PostgreSQL and Kafka | Five service databases and a Kafka broker in KRaft mode | 5434, 19094 |

![Credit system architecture with Angular, Telegram, Keycloak, the gateway, the credit service and Kafka](docs/diagrams/architecture.svg)

### Submission and decision flow

![Angular and Telegram confirmations follow the same request, decision and notification flow](docs/diagrams/credit-flow.svg)

## Local launch

Install JDK 21, Maven 3.9+, Docker with Compose v2, Node.js 24.15+ from the Node 24 release line, and PowerShell. On macOS or Linux use `pwsh` to run the PowerShell scripts. Use `localhost` in the browser so the URL matches the Keycloak client configuration.

Run the setup and start scripts from the repository root.

```powershell
./scripts/setup.ps1
./scripts/start.ps1
```

Setup creates the Git-ignored `.env` and fills missing passwords and the Telegram service-account secret with random local values. Existing values are preserved. The start script runs PostgreSQL, Kafka and Keycloak in Compose, builds the Maven reactor, then starts Eureka, Config, Gateway, Customer, Account, Credit, Notification, Audit and Telegram in that order. Process state and logs live in `.run-local/`. Use `-SkipBuild` after packaging or `-SkipInfrastructure` when the Compose services are already healthy.

Start Angular in a second terminal.

```shell
cd front-end
npm ci
npm start
```

Open [the web application](http://localhost:4200). Angular proxies `/api/**` to the gateway. The REST paths below are relative to `http://localhost:19080`.

Stop Angular with Ctrl+C. From the repository root run `./scripts/stop.ps1 -IncludeInfrastructure` to stop the Java services and Compose infrastructure. Compose volumes persist across restarts. Keycloak imports its realm on the first start. Change credentials for an existing realm through the Keycloak admin console.

### Demo identities

| Username | Keycloak role | Password in local `.env` |
| --- | --- | --- |
| `credit-client` | `CLIENT` | `DEMO_CLIENT_PASSWORD` |
| `second-client` | `CLIENT` | `DEMO_SECOND_CLIENT_PASSWORD` |
| `credit-advisor` | `ADVISOR` | `DEMO_ADVISOR_PASSWORD` |
| `local-admin` | Keycloak administration | `KEYCLOAK_ADMIN_PASSWORD` |

The first two users have separate customer profiles and bank accounts. The `telegram-bot` confidential client receives the `TELEGRAM_BOT` role via its service account. Resource servers validate the issuer, `ebank-api` audience and the authorized party. Customer credit and notification queries use the token subject. Only an advisor can decide a request or read its audit history. The gateway exposes the REST endpoints. The bot alone calls the private MCP endpoint on port 19083.

### Telegram and Groq

1. Open BotFather in Telegram, send `/newbot`, and choose a username ending in `bot`. Store the token in `TELEGRAM_BOT_TOKEN` and the username without `@` in `TELEGRAM_BOT_USERNAME` in your local `.env`. [Telegram BotFather guide](https://core.telegram.org/bots/features#botfather)
2. If the backend is already running, stop it with `./scripts/stop.ps1` and restart with `./scripts/start.ps1 -SkipBuild`.
3. Sign in to Angular as a client. Open **Telegram**, generate the one-use code, then open your bot in a private chat or send the shown `/start` command. The code expires after 10 minutes.
4. Send `/credit`, enter the requested amount and duration, then choose **Confirmer** or **Annuler**. Drafts expire after 15 minutes. The bot uses the same confirmation ID on retries to recover the existing reference.
5. To enable optional AI help, create a key on a Groq Free account and add `GROQ_API_KEY` to `.env`. The default model is `openai/gpt-oss-20b`. Try `/aide crédit`, `/aide Telegram` or `/aide suivi`. Groq receives prewritten help topics. The bot uses built-in help if the key is absent or the provider is unavailable. [Groq Console API Keys](https://console.groq.com/keys), [Groq rate limits](https://console.groq.com/docs/rate-limits)

## REST and event contracts

| Method and path | Access | Behavior |
| --- | --- | --- |
| `GET /customers/me`, `GET /accounts/me` | Client | Own profile and accounts |
| `GET /customers`, `GET /customers/{id}`, `GET /accounts`, `GET /accounts/{id}` | Advisor | Profile and account lookup |
| `POST /credit-requests` | Client | Submit `amount` in MAD and `durationMonths`. Returns 201 with the reference. Angular sends an `Idempotency-Key`. |
| `GET /credit-requests/mine` | Client | Own requests |
| `GET /credit-requests/{reference}` | Owner or advisor | Request detail |
| `GET /credit-requests`, `GET /credit-requests/stats` | Advisor | Filter both channels by submission timestamp. `from` is inclusive and `to` exclusive. |
| `PUT /credit-requests/{reference}/decision` | Advisor | Accept or reject with `accepted` and a nonblank `reason`. Repeated decision attempts return 409. |
| `GET /telegram-link`, `POST /telegram-link/code`, `DELETE /telegram-link` | Client | View, initiate or revoke pairing |
| `GET /notifications` | Client | Own decision notifications |
| `GET /audit/{reference}` | Advisor | Submission and decision history for a reference |

Amounts range from 1,000 to 500,000 MAD with up to two decimal places. Durations range from 6 to 84 whole months. The dashboard's end date includes the full day in the browser timezone. Average decision time covers processed requests submitted during the selected period and is empty when the period has no decisions.

### Kafka and retries

`KAFKA_SERVERS` defaults to `localhost:19094` for host applications. Containers can reach the broker at `kafka:9092`. The `credit-events` topic defaults to three partitions and one replica for the local broker. `CREDIT_EVENT_TOPIC` can override the topic name for all three participants.

The credit database transaction writes the application or decision and an outbox row together. A separate polling transaction sends the row to Kafka after commit, using the credit reference as the message key. The publisher marks it sent after Kafka acknowledges the write. Delivery is at least once, so a retry can resend an identical `eventId`. Notification and Audit use independent consumer groups. Both use `eventId` as their primary key and perform an insert that ignores duplicate keys. Notification inserts only `CREDIT_DECIDED` events.

Inspect local events with the Kafka console consumer.

```shell
docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic credit-events --from-beginning --property print.key=true
```

An event includes `eventId`, `type`, `reference`, the client identity, channel, amount, duration, status and occurrence timestamp. Decision events also carry the reason and advisor identity.

## Verification scenarios

Run `mvn -B -ntp verify` from the root and `npm ci && npm run build` from `front-end`. The Maven suite covers persistence, ownership, final decisions, filtered statistics, pairing, duplicate delivery, and confirmation or cancellation in the bot.

| Scenario | Expected result |
| --- | --- |
| Review and confirm a 50,000 MAD, 24-month Angular request | One `PENDING` request, a displayed reference, and one `CREDIT_SUBMITTED` event |
| Pair a client, submit a different amount through the bot and click Confirm twice | One Telegram request and the same stored reference for any retried confirmation |
| Stop after entering the amount, cancel at the summary, type “oui” or click an expired button | Zero requests for those drafts |
| Reuse a pairing code, or unlink from Angular before confirming | Pairing code replay fails. The obsolete draft cannot submit. |
| Log in as the second client and use the first client's reference | Own requests are visible. The other request returns 403. |
| Use a client token on advisor routes or the MCP endpoint | The request returns 403. Missing or invalid tokens return 401. |
| Submit from both channels. Accept one request and reject the other with reasons | Each decision is final. A competing or repeated decision returns 409. |
| Select periods that include and exclude the submission dates | Counts match the filtered rows for both channels. The average uses accepted and rejected requests only. |
| Check notifications and audit after a decision | The owner sees one notification. The advisor sees deposit and decision events in order. |
| Republish a captured decision with its original key and exact JSON value | Notification and audit counts remain unchanged because the `eventId` already exists. |
| Stop Kafka, submit a request, then restart Kafka | The request remains in the DB. The pending event reaches Kafka after the broker recovers. |

## GitHub Actions

- `backend-ci.yml` builds and tests the Maven reactor with JDK 21 and a Maven cache on pushes and pull requests to `main`.
- `frontend-ci.yml` runs `npm ci` and builds Angular with Node 24 and an npm cache on pushes and pull requests to `main`.
- `docker-publish.yml` validates Docker Compose and the Keycloak realm on pushes to `main` and on manual dispatch. Registry publishing and cloud deployment can be configured separately.
