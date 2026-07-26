# job-scheduler

A distributed job scheduler: submit jobs over a REST API, have them queued via Kafka, executed by a horizontally scalable pool of workers, and tracked to completion — with retries, dead-lettering, and Kubernetes autoscaling under load.

Design in progress — see `docs/superpowers/specs/` once the design doc lands.
