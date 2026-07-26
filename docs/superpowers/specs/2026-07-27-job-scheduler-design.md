# Job Scheduler — Design

## Purpose

A portfolio project demonstrating production-grade backend engineering in Java: a distributed job scheduler where clients submit jobs over a REST API, jobs are queued via Kafka, executed by a horizontally scalable pool of workers, and tracked to completion — with retries, dead-lettering, observability, and Kubernetes-based autoscaling under load.

Goals: show depth on concurrency, distributed messaging, failure handling/idempotency, containerization, and delivery pipelines — the topics that come up in backend/infra system-design interviews. Secondary goal: the finished project should be genuinely usable for the author's own batch jobs (image resizing, report generation, notifications).

Non-goals: this is not a general-purpose product. Auth, HA for Kafka/Postgres, and multi-tenancy are deliberately minimal or absent — called out explicitly below rather than silently skipped.

## Architecture

Gradle multi-module repo, three deployable Spring Boot services plus one shared library:

- **`api-service`** — REST API. Accepts job submissions, writes job state to Postgres, publishes to Kafka, exposes status/webhook-registration endpoints. Stateless, horizontally scalable.
- **`worker-service`** — Kafka consumer (consumer group `job-workers`). Pulls jobs, dispatches to the matching `JobHandler`, updates job state, publishes completion/failure events, fires webhooks. This is the service the Kubernetes HPA scales.
- **`job-common`** — shared DTOs, the `JobHandler` interface, Kafka topic constants. Plain POJOs, no Spring dependency, so both services depend on it without being coupled to each other.
- **Infra:** Kafka (KRaft mode, no Zookeeper), Postgres, Prometheus + Grafana.

### Job handlers (3, chosen to be genuinely demoable rather than stubs)

1. **Image resize** — reads an image, resizes it, writes the output.
2. **Report generation** — queries Postgres, renders a PDF/CSV.
3. **Webhook notification** — calls a mock external HTTP endpoint with retry/backoff.

## Data Flow

**Happy path:**

1. Client `POST /jobs` with `{type, payload}`. API validates against the job type's schema, writes a `PENDING` row to Postgres, publishes a `JobSubmitted` event to `jobs.pending`, returns `202 Accepted` with the job ID.
2. A worker pod in consumer group `job-workers` receives the message, updates the row to `RUNNING`, and runs the matching `JobHandler`.
3. On success: worker writes `SUCCEEDED` + result payload to Postgres, publishes `JobCompleted` to `jobs.completed`, fires the webhook if one was registered.
4. Client polls `GET /jobs/{id}` at any time, or receives the webhook callback on completion.

## Failure Handling

- **Worker crash mid-job:** manual Kafka ack (not auto-commit) — a message is only marked consumed after the handler finishes. If a worker dies before acking, the message is redelivered to another worker in the group after the consumer session timeout. This is the retry mechanism; no custom crash-detection logic needed.
- **Handler throws:** caught explicitly, retry count on the DB row incremented, message republished to a retry topic (`jobs.pending.retry-30s`) that a scheduled consumer replays after a backoff delay, doubling per attempt.
- **Idempotency:** handlers must be safe to run twice, since redelivery and retries both cause reprocessing. Each job carries a unique ID; handlers touching external systems (e.g. the webhook notifier) check-then-act against that ID before executing.
- **Permanent failure (max retries exceeded):** row marked `DEAD_LETTER`, event published to `jobs.dlq`, visible via `GET /jobs?status=DEAD_LETTER`. No silent data loss.
- **Kafka/Postgres unavailable:** API returns `503` rather than accepting a job it can't durably record. Resilience4j wraps both dependencies so transient blips don't cascade.

## Testing Strategy

- **Unit tests (JUnit 5 + Mockito):** job handlers in isolation, retry/backoff logic, status transition rules (e.g. `SUCCEEDED → RUNNING` must be rejected).
- **Integration tests (Testcontainers):** real Kafka + Postgres per test run, verifying the actual produce/consume/ack cycle and DB writes rather than mocks.
- **Contract tests:** `job-common` DTOs get a suite ensuring API and worker stay in sync on wire format.
- **Load/chaos test (manual, for the demo):** a script that bursts jobs and kills a worker pod mid-run, producing the redelivery and HPA-scaling evidence used in the README/demo video.

## Deployment & Observability

- **Local dev:** `docker-compose.yml` — Kafka, Postgres, `api-service`, `worker-service` (3 replicas), Prometheus, Grafana. `docker-compose up` brings up the full system.
- **Kubernetes:** Helm chart. `api-service` as a fixed-replica stateless Deployment; `worker-service` as a Deployment with HPA. HPA starts on CPU utilization (simplest to demo reliably); KEDA-based scaling on Kafka consumer lag is a documented stretch goal, not required for v1. Postgres and Kafka run as StatefulSets for the demo only — not production-grade HA, called out explicitly in the README as a deliberate scope cut.
- **Observability:** Spring Actuator + Micrometer expose `/metrics`, scraped by Prometheus. Grafana dashboards cover queue depth, job throughput, success/failure rate, and worker pod count over time — this is what makes the autoscaling demo legible rather than "trust me it scaled."
- **CI/CD:** GitHub Actions — on push: build, run unit + integration tests (Testcontainers-in-CI), build Docker images, push to GitHub Container Registry tagged by commit SHA. No auto-deploy to a live cluster; the README documents local `kind`/`minikube` deploy steps instead.
- **API docs + auth:** springdoc-openapi (Swagger UI at `/swagger-ui.html`). JWT bearer auth on write endpoints (`POST /jobs`); read endpoints left open for demo convenience — a noted scope simplification, not a production auth model.

## Repo Structure

```
job-scheduler/
  api-service/            # Spring Boot REST API
  worker-service/         # Spring Boot Kafka consumer + job handlers
  job-common/             # shared DTOs, JobHandler interface, topic constants
  docker-compose.yml
  helm/job-scheduler/     # Helm chart (Deployments, Services, HPA, ConfigMaps)
  .github/workflows/      # CI pipeline
  docs/superpowers/specs/ # design docs
  build.gradle.kts / settings.gradle.kts
```

## Explicitly Out of Scope (v1)

- No frontend/dashboard — demo via Swagger UI, Postman, and Grafana.
- No production-grade HA for Kafka/Postgres (single-node StatefulSets for the demo).
- No multi-tenancy or fine-grained authorization — a single JWT bearer scheme gates writes.
- KEDA/consumer-lag-based autoscaling is a stretch goal; v1 HPA is CPU-based.
