# job-scheduler

A distributed job scheduler: submit jobs over a REST API, have them queued via Kafka, executed by a horizontally scalable pool of workers, and tracked to completion — with retries, dead-lettering, and Kubernetes autoscaling under load.

## Current status

Core loop implemented: submit → queue (Kafka) → execute (worker) → track (Postgres). See `docs/superpowers/specs/2026-07-27-job-scheduler-design.md` for the full design and `docs/superpowers/plans/` for implementation plans.

## Running locally

```bash
docker compose up --build --scale worker-service=3
```

Submit a job:

```bash
curl -X POST http://localhost:8080/jobs \
  -H "Content-Type: application/json" \
  -d '{"type":"image-resize","payload":"{\"inputPath\":\"/tmp/input.png\",\"outputPath\":\"/tmp/output.png\",\"width\":64,\"height\":64}"}'
```

Note: `inputPath`/`outputPath` are resolved inside the worker container's filesystem, so the input file needs to exist there first (e.g. `docker cp input.png <worker-container>:/tmp/input.png`) — and since jobs load-balance across replicas, you may need to copy it into each worker container.

Check status:

```bash
curl http://localhost:8080/jobs/<id>
```

## Running tests

```bash
./gradlew test
```

Integration tests use Testcontainers and require Docker running locally.
