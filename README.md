# job-scheduler

A distributed job scheduler: submit jobs over a REST API, have them queued via Kafka, executed by a horizontally scalable pool of workers, and tracked to completion — with retries, dead-lettering, and Kubernetes autoscaling under load.

## Current status

Core loop implemented: submit → queue (Kafka) → execute (worker) → track (Postgres). Retries, dead-lettering, observability, and Kubernetes autoscaling are designed (see spec) but not yet implemented — deferred to later plans. See `docs/superpowers/specs/2026-07-27-job-scheduler-design.md` for the full design and `docs/superpowers/plans/` for implementation plans.

## Running locally

```bash
docker compose up --build --scale worker-service=3
```

Wait a few seconds after startup for Postgres/Kafka to become ready before submitting a job (see "Known limitations" below).

Submit a job:

```bash
curl -X POST http://localhost:8080/jobs \
  -H "Content-Type: application/json" \
  -d '{"type":"image-resize","payload":"{\"inputPath\":\"/tmp/input.png\",\"outputPath\":\"/tmp/output.png\",\"width\":64,\"height\":64}"}'
```

Check status:

```bash
curl http://localhost:8080/jobs/<id>
```

### Known limitations

- **`inputPath`/`outputPath` are resolved inside the worker container's filesystem**, so the input file needs to exist there first. Find the running worker container names with `docker compose ps`, then copy the file into each one (jobs load-balance across replicas, so any worker might pick up the job):
  ```bash
  docker compose ps
  docker cp input.png <worker-container-name>:/tmp/input.png
  ```
- **The first request right after startup can fail** if Postgres or Kafka isn't ready yet. Every `depends_on` in `docker-compose.yml` waits only for the container process to start, not for the service to actually be ready to accept connections (a documented, deliberately deferred gap — see the comment above the `worker-service` block). `restart: on-failure` makes a first-boot crash self-healing, but a request sent too early can still fail; wait a few seconds after `docker compose up` before submitting a job.

## Running tests

```bash
./gradlew test
```

Integration tests use Testcontainers and require Docker running locally.
