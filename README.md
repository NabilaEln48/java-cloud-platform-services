# Java Cloud Platform Services

A cloud platform control-plane API built with Java 21 and Spring Boot 3.4.1. It models the core of a small cloud provider: tenants on subscription plans with quotas, regions with capacity, service instances with a strict lifecycle, deployments that provision instances, usage metering, and monthly cost estimation from example pricing.

## What it does

- **Tenants** on FREE / PRO / ENTERPRISE plans, each with a total instance quota and a per-type quota. Suspended tenants cannot deploy.
- **Regions** (seeded: `ca-central-1`, `ca-west-1`, `us-east-1`, `eu-west-1`) with capacity units; every instance size consumes units while it is not terminated, and provisioning beyond capacity is rejected.
- **Service instances** of type COMPUTE, STORAGE, DATABASE, QUEUE or CACHE, in sizes SMALL to XLARGE, with the lifecycle `PROVISIONING -> RUNNING -> STOPPED -> RUNNING ... -> TERMINATED`. Illegal transitions return HTTP 409.
- **Deployments** provision instances: creating one validates tenant status, plan quota, region capacity and name uniqueness, records each provisioning step, and either completes synchronously (default) or stays RUNNING until an explicit complete/fail call, which models an asynchronous provisioner deterministically. A failed deployment terminates its instance and frees quota and capacity.
- **Usage metering**: usage events per instance (CPU_HOURS, STORAGE_GB, REQUESTS) with monthly per-tenant summaries aggregated by metric and by instance type.
- **Cost estimation**: monthly estimate per tenant = projected cost of RUNNING instances (example hourly rate x 730 hours) + metered usage cost for the month, with a per-instance breakdown.
- **Platform stats**: tenant/instance/deployment counts by state, type and status, plus per-region utilization.

Seed data (a demo PRO tenant with two running instances and usage events) is created on startup so the API returns data immediately.

## Architecture

Layered Spring Boot application, package root `com.eln.cloudplatform`:

- `model` — JPA entities (Tenant, Region, ServiceInstance, Deployment, UsageEvent) and enums. The lifecycle rules live in `InstanceState.canTransitionTo`, and plan quotas live on `PlanTier`.
- `repository` — Spring Data JPA repositories, with JPQL search queries for nullable filters (tenant, state, type, region, status, metric).
- `service` — business rules: `QuotaService` (plan limits; terminated instances do not consume quota), `RegionService` (capacity accounting), `DeploymentService` (provisioning orchestration and step recording), `InstanceService` (lifecycle transitions), `UsageService` (metering and monthly aggregation), `CostService` + `PricingCatalog` (example rates and estimate math), `StatsService`.
- `controller` — REST endpoints with Jakarta validation and pagination (`Pageable`) on list endpoints.
- `dto` — request/response records; entities are never serialized directly.
- `exception` — `NotFoundException` (404) and `ConflictException` (409) mapped by a global handler to a consistent error body (`timestamp`, `status`, `error`, `message`).
- `config` — `DataInitializer` seed data.

Default datasource is in-memory H2; a `postgres` profile (used by docker-compose) switches to PostgreSQL 16.

## Example pricing

These rates are illustrative values defined in `PricingCatalog` for estimation only — they are not quotes from any real provider. Instance hourly price = base rate x size multiplier (SMALL x1, MEDIUM x2, LARGE x4, XLARGE x8). Monthly projection assumes 730 hours.

| Type     | SMALL ($/hour) | MEDIUM | LARGE | XLARGE |
|----------|---------------:|-------:|------:|-------:|
| COMPUTE  | 0.05 | 0.10 | 0.20 | 0.40 |
| STORAGE  | 0.02 | 0.04 | 0.08 | 0.16 |
| DATABASE | 0.08 | 0.16 | 0.32 | 0.64 |
| QUEUE    | 0.03 | 0.06 | 0.12 | 0.24 |
| CACHE    | 0.04 | 0.08 | 0.16 | 0.32 |

Metered usage: CPU_HOURS $0.05/hour, STORAGE_GB $0.023/GB, REQUESTS $0.000002/request. The same table is available at `GET /api/pricing`.

Plan quotas: FREE 3 instances total / 2 per type, PRO 20 / 10, ENTERPRISE 100 / 50.

## Run it

Requires JDK 21 and Maven.

```bash
mvn spring-boot:run
# or build and run the jar
mvn package -DskipTests && java -jar target/java-cloud-platform-services-0.1.0.jar
```

With Docker (app + PostgreSQL):

```bash
docker compose up --build
```

Run the tests:

```bash
mvn test
```

## API

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/tenants` | Create a tenant (`name`, `planTier`) |
| GET | `/api/tenants` | List tenants (paginated) |
| GET | `/api/tenants/{id}` | Get a tenant |
| PATCH | `/api/tenants/{id}` | Change plan tier and/or status |
| GET | `/api/tenants/{id}/quota` | Quota used vs limit, total and per type |
| GET | `/api/tenants/{id}/usage?month=YYYY-MM` | Monthly usage summary by metric and instance type |
| GET | `/api/tenants/{id}/cost-estimate?month=YYYY-MM` | Monthly cost estimate with breakdown |
| POST | `/api/regions` | Create a region (`code`, `name`, `capacityUnits`) |
| GET | `/api/regions` | List regions with used capacity |
| GET | `/api/regions/{code}` | Get a region by code |
| POST | `/api/deployments` | Deploy an instance (validates quota + capacity) |
| GET | `/api/deployments?tenantId=&status=` | List deployments (paginated, filterable) |
| GET | `/api/deployments/{id}` | Get a deployment with its recorded steps |
| POST | `/api/deployments/{id}/complete` | Complete a RUNNING deployment (instance -> RUNNING) |
| POST | `/api/deployments/{id}/fail` | Fail a RUNNING deployment (instance -> TERMINATED) |
| GET | `/api/instances?tenantId=&state=&type=&regionCode=` | List instances (paginated, filterable) |
| GET | `/api/instances/{id}` | Get an instance |
| POST | `/api/instances/{id}/start` | STOPPED -> RUNNING |
| POST | `/api/instances/{id}/stop` | RUNNING -> STOPPED |
| POST | `/api/instances/{id}/terminate` | Any non-terminated state -> TERMINATED |
| POST | `/api/usage` | Record a usage event (`instanceId`, `metric`, `quantity`, optional `recordedAt`) |
| GET | `/api/usage?instanceId=&tenantId=&metric=` | List usage events (paginated, filterable) |
| GET | `/api/stats` | Platform counts and region utilization |
| GET | `/api/pricing` | Example pricing table |
| GET | `/api/health` | Health check |

### Examples

```bash
# Create a tenant
curl -X POST localhost:8080/api/tenants -H 'Content-Type: application/json' \
  -d '{"name":"acme","planTier":"PRO"}'

# Deploy a compute instance (provisions synchronously by default)
curl -X POST localhost:8080/api/deployments -H 'Content-Type: application/json' \
  -d '{"tenantId":2,"regionCode":"ca-central-1","instanceName":"api","type":"COMPUTE","sizeTier":"MEDIUM","version":"2.0.0"}'

# Deploy asynchronously, then complete it explicitly
curl -X POST localhost:8080/api/deployments -H 'Content-Type: application/json' \
  -d '{"tenantId":2,"regionCode":"ca-central-1","instanceName":"worker","type":"QUEUE","sizeTier":"SMALL","version":"1.0.0","autoComplete":false}'
curl -X POST localhost:8080/api/deployments/3/complete

# Record usage and read the monthly summary / cost estimate
curl -X POST localhost:8080/api/usage -H 'Content-Type: application/json' \
  -d '{"instanceId":3,"metric":"REQUESTS","quantity":500000}'
curl 'localhost:8080/api/tenants/2/usage'
curl 'localhost:8080/api/tenants/2/cost-estimate'

# Lifecycle and quota
curl -X POST localhost:8080/api/instances/3/stop
curl localhost:8080/api/tenants/2/quota
curl localhost:8080/api/stats
```

## Design trade-offs

- **Deterministic provisioning.** Real provisioners are asynchronous and can fail; here completion is explicit (`autoComplete`, or complete/fail endpoints) instead of random, so behaviour is reproducible and testable while still exercising the PROVISIONING state and failure path.
- **Quota counts non-terminated instances.** Provisioning and stopped instances still hold their slot, matching how reserved capacity works; terminating frees quota and region capacity immediately.
- **Denormalised tenant on usage events** keeps monthly aggregation a single query at the cost of one extra column.
- **Example pricing in code** keeps the estimator self-contained; a production system would load rates from a pricing service or database with effective dates.
- **H2 by default, PostgreSQL via profile** so the project runs anywhere with zero setup, while docker-compose demonstrates the production-shaped datasource.

Made by ELN
