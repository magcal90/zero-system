# Zero System Docker & Cloud Demo

This guide explains how to run the Zero System locally with Docker Compose and how to lift the same stack into a cloud demo by targeting a remote Docker host.

---

## 1. Local Docker Compose Demo

**Prerequisites**
- Docker Desktop or the Docker Engine + Compose Plugin (v2.24+ recommended)
- 8 GB RAM available (Kafka, Kafka Connect, Postgres, and the current service stack)
- Maven is not required locally because images are built via multi-stage Dockerfiles

**Steps**
1. Build images (uses the generic `docker/Dockerfile.service` for every service module):
   ```sh
   make docker-build
   ```
2. Launch the stack in the background:
   ```sh
   make docker-up
   ```
3. Verify containers:
   ```sh
   docker compose ps
   ```
4. Access the services:
   - Wagering REST: <http://localhost:8081>
   - Pool REST: <http://localhost:8082>
   - Event REST: <http://localhost:8083>
   - Settlement REST: <http://localhost:8084>
   - Wallet REST: <http://localhost:8085>
   - Dividend REST: <http://localhost:8086>
   - Orchestrator REST: <http://localhost:8087>
   - Notification REST: <http://localhost:8089>
   - Event-Info REST: <http://localhost:8090>
   - Online-Sale REST: <http://localhost:8091>
   - Kafka UI: <http://localhost:8088>
   - Kafka Connect: <http://localhost:18083>
5. Stop everything:
   ```sh
   make docker-down
   ```

> The Postgres data directory is persisted in the `zero-postgres-data` Docker volume so you can tear down and restart the stack without losing state. Remove it with `docker volume rm zero-postgres-data` if you want a clean slate.

---

## 2. Publishing Images to a Registry

Publishing the build artifacts lets you reproduce the demo in any environment without rebuilding source code.

1. Authenticate with your registry (example: GitHub Container Registry):
   ```sh
   echo "$GITHUB_TOKEN" | docker login ghcr.io -u "$GITHUB_USER" --password-stdin
   ```
2. Build images and tag them for the registry (Compose automatically namespaces images as `zero-system-<service>`):
   ```sh
   make docker-build
   ```
3. Tag each image (example namespace `ghcr.io/your-org/zero`):
   ```sh
   for svc in event-service wagering-service pool-service dividend-service settlement-service wallet-service orchestrator-service notification-service event-info-service online-sale-service; do
     docker tag zero-system-${svc} ghcr.io/your-org/zero/${svc}:latest
     docker push ghcr.io/your-org/zero/${svc}:latest
   done
   ```
4. Push infrastructure images if you plan to re-use them (Kafka/Postgres are public and can be pulled where needed, so no extra work is required).

---

## 3. Cloud Demo via Remote Docker Context

You can run the same Compose file on any VM (AWS EC2, Azure VM, GCP Compute Engine, etc.) by targeting it as a remote Docker host.

1. Provision a VM with:
   - Docker Engine + Compose plugin installed
   - Open inbound ports 22 (SSH), 8081-8091 (REST APIs), 8088 (Kafka UI), 18083 (Kafka Connect), 9091 (gRPC), 5432 (if remote DB access needed)
   - At least 4 vCPUs and 8 GB RAM
2. Copy the repository (or just `docker-compose.yml` and the `docker` directory) to the VM **OR** keep files locally and use Docker remoting.
3. (Recommended) Create a Docker context that tunnels over SSH:
   ```sh
   docker context create zero-cloud --docker "host=ssh://ubuntu@<public-ip>"
   docker context use zero-cloud
   ```
4. Pull previously published images (or let Compose build remotely if you kept the source tree):
   ```sh
   docker compose pull        # uses the tags pushed in section 2
   ```
   > If you want to build on the VM instead, run `docker compose build`.
5. Launch the stack on the VM:
   ```sh
   docker compose up -d
   ```
6. Confirm everything is healthy:
   ```sh
   docker compose ps
   docker compose logs -f wagering-service   # tail one service
   ```
7. When finished with the demo:
   ```sh
   docker compose down
   docker volume rm zero-postgres-data
   docker context use default
   ```

**Notes**
- Remote Docker contexts let you run Compose without copying files manually; they are ideal for short-lived demo environments.
- The current Compose stack covers `event-service`, `wagering-service`, `pool-service`, `dividend-service`, `settlement-service`, `wallet-service`, `orchestrator-service`, `notification-service`, `event-info-service`, and `online-sale-service`, plus Kafka, Kafka Connect, Postgres, and Kafka UI.
- If you prefer a managed service, the published images from section 2 can be used directly with AWS ECS/Fargate, Azure Container Apps, Google Cloud Run jobs, or any orchestration layer that supports multi-container deployments. Map the service environment variables from `docker-compose.yml` when creating tasks.

---

## 4. Health, Logs, and Observability

- Each service uses Spring Boot Actuator; the health endpoint is available at `/actuator/health`.
- Kafka UI provides topic visibility at `localhost:8088`.
- Kafka Connect exposes connector status at `localhost:18083/connectors`.
- Tail combined logs locally with `docker compose logs -f`.
- For cloud demos, consider piping logs to CloudWatch, Azure Monitor, or Stackdriver; all services write to STDOUT, so integration is straightforward.

---

## 5. Troubleshooting Tips

- **Postgres init failures**: remove the `zero-postgres-data` volume and re-run `make docker-up`.
- **Services restart loop**: double-check Kafka connectivity (`kafka` container healthy) and database credentials (match the defaults in `docker/postgres/init-multi-db.sql`).
- **Port conflicts**: edit the host bindings in `docker-compose.yml` if 8081-8091 or 18083 are already used locally.
- **Low memory**: reduce the stack by commenting out services you do not need in `docker-compose.yml`; the Dockerfiles are generic.
