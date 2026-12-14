# SafeRoute on Camunda 8

This project checks temperature readings from refrigerated trucks and creates an alert when the cargo is at risk. The scenario comes from SafeRoute, a sensor monitoring project I'm building. Here the rules run as a BPMN process on a local Camunda 8, and Java job workers do the work.

Vaccines and food have to stay between 2 and 8 °C. The process classifies each reading like this:

| Temperature | Result | What happens |
|---|---|---|
| 2 to 8 °C | NORMAL | The process ends |
| 0 to 12 °C, outside 2-8 | WARNING | An alert is created |
| below 0 or above 12 °C | CRITICAL | An alert is created |
| missing, or outside -40 to 85 °C | invalid | The reading is rejected, the sensor is probably broken |

## The process

![Sensor reading check](docs/process.png)

Each reading sent to `POST /api/readings` starts one process instance.

1. `Evaluate reading` is a service task (job type `evaluate-reading`). The worker classifies the reading and writes `severity` and `reason` to the process. If the data is invalid, it throws the BPMN error `INVALID_READING` and a boundary event catches it.
2. The `Severity?` gateway ends the process for `NORMAL`. Everything else takes the default flow.
3. `Create alert` is a service task (job type `create-alert`). The worker saves the alert and sends it to a notification channel. The channel is simulated, and you can turn it off to see retries and incidents.

## Running it

You need Docker, Java 21 and Maven 3.9. On a Mac: `brew install openjdk@21 maven`.

```bash
# start Camunda (Zeebe, Operate and Tasklist in one container, with H2 storage)
docker compose up -d
docker compose ps            # wait for "healthy"

# start the workers, this also deploys the BPMN
mvn spring-boot:run

# in another terminal, send one reading of each kind
./scripts/send-readings.sh

# list the alerts the worker created
curl -s http://localhost:8090/api/alerts
```

Open Operate at http://localhost:8080/operate (user `demo`, password `demo`). Every reading is a process instance there, and you can see the path it took.

| What | Where |
|---|---|
| Operate and Tasklist | http://localhost:8080 |
| Zeebe gRPC | localhost:26500 |
| Worker app | http://localhost:8090 |
| Swagger UI | http://localhost:8090/swagger-ui.html |
| OpenAPI JSON | http://localhost:8090/v3/api-docs |

### Demo: the notification provider goes down

```bash
# turn the provider off
curl -X POST http://localhost:8090/api/notification-channel/outage

# send a critical reading
curl -X POST http://localhost:8090/api/readings \
  -H "Content-Type: application/json" -d '{"sensorId": "truck-09", "temperature": 15.0}'
```

The worker log shows three attempts, 10 seconds apart. After the third, Operate shows an incident on `Create alert`. Turn the provider back on:

```bash
curl -X DELETE http://localhost:8090/api/notification-channel/outage
```

Then open the incident in Operate and click Retry. The job runs again, the alert is created and the instance finishes. Nothing is lost and nobody has to send the reading again.

### Demo: the worker dies

Stop the app with Ctrl+C and send a reading. The instance waits on `Evaluate reading` in Operate. Start the app again and it picks up the job. The engine keeps the state, so the worker doesn't have to.

### Tests

```bash
mvn test
```

The unit tests cover the temperature rules, including the limits, and the idempotency of the alert. They don't need Camunda.

### Everything in containers

The worker also runs in a container, so the machine needs neither Java nor Maven:

```bash
docker compose --profile app up -d --build
./scripts/smoke-test.sh      # sends 5 readings and checks the result in the app and in Camunda
docker compose --profile app down -v
```

Without `--profile app` only Camunda starts. I use that while coding and run the app from the IDE.

## CI

GitHub Actions runs on every push and pull request (`.github/workflows/ci.yml`):

```
 build (mvn verify) ---+
                       +---> e2e (Camunda + worker in Docker) ---> publish image (main only)
 lint-bpmn ------------+
```

- `build` compiles and runs the unit tests.
- `lint-bpmn` runs bpmnlint on the model.
- `e2e` starts Camunda and the worker with the same compose file I use locally, then runs `scripts/smoke-test.sh`. If it fails, the job prints the container logs.
- `publish` pushes the image to GitHub Container Registry with the commit sha and `latest` as tags. It only runs on `main`, after `e2e` passed. To roll back, deploy the previous sha tag.

Dependabot opens a pull request every week for new versions of Maven dependencies, GitHub Actions and base images, and the pipeline tests each one.

The pipeline stops at the image. Deploying it is listed under production below.

## Design decisions

### Java and the Spring Boot starter

Camunda maintains the Java client and the Spring Boot starter itself, so this is the best documented option. The Python client is a community project. Java is also the language I use most.

With the starter, a method annotated with `@JobWorker` becomes a worker. `@Variable` maps process variables to parameters, and the return value goes back to the process when the job completes. Throwing `CamundaError.bpmnError` or `CamundaError.jobError` decides how a failure is handled.

I used the Spring Boot 3 starter (`camunda-spring-boot-3-starter` 8.10.13), because the default starter in 8.10 already moved to Spring Boot 4 and Spring Boot 3.5 is still what most projects run.

The workers stay thin. They read variables, call a plain class (`ReadingEvaluator` or `AlertService`) and translate errors. That lets me test the rules without the engine. Both workers live in one app because the domain is small. Splitting them later doesn't touch the BPMN, since the process only knows job types.

### The shape of the process

I used two service tasks because evaluating and notifying fail for different reasons. If the provider is down, only `Create alert` is retried, and Operate shows which step stopped.

The worker returns `severity` and the gateway draws the decision in the model, so anyone reading the diagram sees that a normal reading ends the process.

The alert path is the default flow and only `NORMAL` has a condition. If a new severity appears, it becomes an alert instead of being dropped. For monitoring, a false alarm costs less than a missed one.

Invalid data has its own end event, `Reading rejected`, and the reason is saved in `rejectionReason`. A broken sensor is an expected business case, so I didn't model it as a technical error.

Each reading gets its own instance, which makes it easy to trace. The trade-offs section says when that stops working.

### Errors and retries

| Situation | How it's handled |
|---|---|
| Invalid reading | The worker throws the BPMN error `INVALID_READING` and the process takes the `Reading rejected` path. No retry, because the same data would fail again. |
| Notification channel down | The worker fails the job with `retries - 1` and a 10 s backoff. Each service task has 3 retries in the BPMN. When they run out, Camunda opens an incident and the instance waits for a person. After the fix, someone retries the incident in Operate. |
| Worker crashes during a job | Every job has a 30 s timeout. After that, Camunda offers the job again and a worker picks it up, the same one after a restart or another one. |
| Worker offline | Jobs wait in the engine until a worker connects. |
| Bug in the worker | The starter fails the job and the retry and incident flow applies. |

Because of the timeout, a job can run more than once. So the alert worker is idempotent. The alert id comes from the process instance key (`ALERT-<key>`), and a second run finds the alert already saved. The alert is saved before the notification is sent, so a retry after a notification failure reuses it.

### Container and pipeline

- The Dockerfile has two stages. Maven and the JDK stay in the build stage, and the final image has only the JRE and the jar.
- A cache mount keeps the Maven downloads between builds without adding them to a layer.
- The container runs as a non-root user.
- `MaxRAMPercentage=75` makes the JVM size its heap from the 512 MB container limit, not from the host memory.
- CI uses the same compose file as my laptop, so setup problems show up early.
- The pipeline has a smoke test because unit tests can't tell if the job types in the BPMN match the workers, or if the gateway reads the right variable. Only the real engine can.
- The smoke test compares counts before and after, instead of expecting exact numbers, so it can run more than once on the same stack.

### Trade-offs

- One instance per reading is simple, but a real fleet sends a reading every few seconds. At that volume I would filter or aggregate before the engine, for example starting a process only for out-of-range readings, or one per trip.
- The rules are in Java, not DMN. That was faster to write and test, but changing a threshold needs a deploy. A DMN table would let the business change it in the model, and would also handle thresholds per cargo type.
- The alert store is in memory and the channel is simulated. The demo is self-contained, but alerts are lost on restart.
- Three retries with a fixed 10 s backoff make the incident show up in half a minute. A real outage needs exponential backoff over a longer time.
- I used H2 and no Connectors. The full compose brings Elasticsearch, Keycloak and Optimize, which is too much for an 8 GB laptop. The light setup still has Zeebe, Operate and Tasklist.
- The app deploys the BPMN on startup with `@Deployment`, so model and code are versioned together. In a team I would deploy the model from the pipeline.

### What I would change for production

- Test each path of the BPMN with Camunda Process Test: normal, alert, invalid and incident.
- Store alerts in PostgreSQL with a unique constraint on the alert id, so the database guarantees idempotency.
- Send notifications through an outbound connector or a separate service, using the alert id as an idempotency key.
- For critical alerts, add a user task in Tasklist so an operator acknowledges it, with a timer that escalates if nobody does.
- Move the rules to DMN, with thresholds per cargo type.
- Run Camunda on Kubernetes with the Helm chart, more than one broker and partition, and Elasticsearch, OpenSearch or PostgreSQL instead of H2. Run the workers as several replicas, since job activation already spreads the work.
- Manage the cluster, the alerts database and the secondary storage with Terraform, with remote state and one folder per environment. The pipeline would run `terraform plan` on pull requests and `apply` after review.
- Deploy automatically to staging after the image is published (Helm upgrade with the sha tag), run the smoke test there, and promote the same image to production after approval.
- Use OIDC instead of basic auth, credentials from a secret store, and TLS between the workers and the cluster.
- Build dashboards from the Micrometer job metrics and alert on open incidents, so nobody has to watch Operate.
- Use exponential backoff based on how long the provider usually stays down.

## Project layout

```
docker-compose.yaml          local Camunda 8.10, plus the worker with --profile app
camunda/application.yaml     Camunda config: H2 storage, basic auth, demo user
Dockerfile                   image for the worker app
src/main/resources/bpmn/     the BPMN model, deployed by the app on startup
src/main/java/.../reading/   evaluation rules and the evaluate-reading worker
src/main/java/.../alert/     alert store, notification channel and the create-alert worker
src/main/java/.../api/       REST endpoints and Swagger configuration
scripts/send-readings.sh     sends one reading of each kind
scripts/smoke-test.sh        end-to-end check used locally and in CI
.github/workflows/ci.yml     build, BPMN lint, end-to-end test, image publish
.github/dependabot.yml       weekly dependency updates
.bpmnlintrc                  BPMN lint rules
```
