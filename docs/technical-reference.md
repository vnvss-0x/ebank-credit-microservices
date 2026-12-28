# Technical reference

See the [README](../README.md) for the live demo and local setup.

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
