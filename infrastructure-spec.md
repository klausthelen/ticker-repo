# Infrastructure Specification — Ticker Dividend Calculator

This document is the authoritative cloud architecture reference for the Ticker
Dividend Calculator project. All Terraform modules must be derived exclusively
from the definitions below. Everything must be written and configured in English.

---

## 1. Overview

| Concern | AWS Service |
|---------|------------|
| Source control | AWS CodeCommit |
| Container registry | Amazon ECR |
| Networking | VPC, Subnets, IGW, NAT Gateway |
| Compute | Amazon ECS on AWS Fargate |
| Cache / persistence | Amazon ElastiCache for Redis |
| Load balancing | Application Load Balancer (ALB) |
| Access control | Security Groups |

---

## 2. Source Control

**Service:** AWS CodeCommit

| Attribute | Value |
|-----------|-------|
| Repository name | `ticker-ai-agent-repo` |
| Description | Source repository for the Ticker Dividend Calculator Spring Boot application |
| Default branch | `main` |

---

## 3. Container Registry

**Service:** Amazon Elastic Container Registry (ECR)

| Attribute | Value |
|-----------|-------|
| Repository name | `ticker-spring-app` |
| Mutability | `MUTABLE` — allows overwriting tags (e.g. `latest`) |
| Image scanning | Scan on push enabled |
| Encryption | AES-256 (default AWS-managed) |

Docker images produced by the multi-stage `Dockerfile` are pushed here and
pulled by ECS Fargate task definitions at deploy time.

---

## 4. Networking

**Service:** Amazon VPC

### 4.1 VPC

| Attribute | Value |
|-----------|-------|
| Name | `ticker-vpc` |
| CIDR block | `10.0.0.0/16` |
| DNS hostnames | Enabled |
| DNS resolution | Enabled |

### 4.2 Subnets

Two Availability Zones (AZ-a and AZ-b) are used throughout for high availability.

| Name | Type | AZ | CIDR | Purpose |
|------|------|----|------|---------|
| `ticker-public-subnet-a` | Public | AZ-a | `10.0.1.0/24` | ALB node |
| `ticker-public-subnet-b` | Public | AZ-b | `10.0.2.0/24` | ALB node |
| `ticker-private-subnet-a` | Private | AZ-a | `10.0.3.0/24` | Fargate tasks + ElastiCache |
| `ticker-private-subnet-b` | Private | AZ-b | `10.0.4.0/24` | Fargate tasks + ElastiCache |

### 4.3 Internet Gateway

| Attribute | Value |
|-----------|-------|
| Name | `ticker-igw` |
| Attached to | `ticker-vpc` |

Used by the public subnets to route egress traffic to the internet and to
receive inbound traffic forwarded by the ALB.

### 4.4 NAT Gateway

| Attribute | Value |
|-----------|-------|
| Name | `ticker-nat-gw` |
| Placement | `ticker-public-subnet-a` |
| Elastic IP | 1 allocated EIP |
| Purpose | Allows Fargate tasks in private subnets to reach the internet (e.g. ECR image pulls) without being publicly addressable |

### 4.5 Route Tables

| Route Table | Associated Subnets | Default Route Target |
|-------------|-------------------|---------------------|
| `ticker-public-rt` | public-a, public-b | Internet Gateway |
| `ticker-private-rt` | private-a, private-b | NAT Gateway |

---

## 5. Compute — AWS ECS / Fargate

**Service:** Amazon ECS Cluster + AWS Fargate

### 5.1 ECS Cluster

| Attribute | Value |
|-----------|-------|
| Name | `ticker-cluster` |
| Capacity provider | `FARGATE` |
| Container insights | Enabled |

### 5.2 Task Definition

| Attribute | Value |
|-----------|-------|
| Family name | `ticker-task` |
| Launch type | `FARGATE` |
| Network mode | `awsvpc` |
| CPU | `256` (0.25 vCPU) |
| Memory | `512` MB (0.5 GB) |
| Container name | `ticker-app` |
| Container image | `<account_id>.dkr.ecr.<region>.amazonaws.com/ticker-spring-app:latest` |
| Container port | `8080` |
| Essential | `true` |

**Environment variables injected into the container at runtime:**

| Variable | Value |
|----------|-------|
| `SPRING_DATA_REDIS_HOST` | ElastiCache primary endpoint (injected via Terraform output) |
| `SPRING_DATA_REDIS_PORT` | `6379` |

### 5.3 ECS Service

| Attribute | Value |
|-----------|-------|
| Name | `ticker-service` |
| Cluster | `ticker-cluster` |
| Task definition | `ticker-task` |
| Launch type | `FARGATE` |
| Desired count | `1` |
| Subnets | `ticker-private-subnet-a`, `ticker-private-subnet-b` |
| Security group | `ticker-fargate-sg` (see Section 7) |
| Assign public IP | `DISABLED` |
| Load balancer | Attached to ALB target group on port `8080` |

---

## 6. Cache / Persistence — Amazon ElastiCache for Redis

**Service:** Amazon ElastiCache (Redis engine)

| Attribute | Value |
|-----------|-------|
| Cluster id | `ticker-redis` |
| Engine | `redis` |
| Engine version | `7.x` (latest stable) |
| Node type | `cache.t3.micro` |
| Number of nodes | `1` |
| Port | `6379` |
| Subnet group name | `ticker-redis-subnet-group` |
| Subnets in group | `ticker-private-subnet-a`, `ticker-private-subnet-b` |
| Security group | `ticker-redis-sg` (see Section 7) |
| At-rest encryption | Enabled |
| In-transit encryption | Enabled |

The ElastiCache cluster is provisioned exclusively inside the private subnets
and is not reachable from the public internet.

---

## 7. Security Groups

All rules follow the principle of least privilege. No inbound rule permits
traffic beyond what is strictly required for the service to function.

### 7.1 ALB Security Group — `ticker-alb-sg`

| Direction | Protocol | Port | Source / Destination | Purpose |
|-----------|----------|------|----------------------|---------|
| Inbound | TCP | 80 | `0.0.0.0/0` | Accept public HTTP traffic |
| Outbound | TCP | 8080 | `ticker-fargate-sg` | Forward requests to Fargate tasks |

### 7.2 Fargate Security Group — `ticker-fargate-sg`

| Direction | Protocol | Port | Source / Destination | Purpose |
|-----------|----------|------|----------------------|---------|
| Inbound | TCP | 8080 | `ticker-alb-sg` | Accept traffic from ALB only |
| Outbound | TCP | 6379 | `ticker-redis-sg` | Connect to ElastiCache Redis |
| Outbound | TCP | 443 | `0.0.0.0/0` | Pull images from ECR; call AWS APIs |

### 7.3 Redis Security Group — `ticker-redis-sg`

| Direction | Protocol | Port | Source / Destination | Purpose |
|-----------|----------|------|----------------------|---------|
| Inbound | TCP | 6379 | `ticker-fargate-sg` | Accept connections from Fargate only |
| Outbound | (none) | — | — | No outbound traffic required |

---

## 8. Load Balancing

**Service:** Application Load Balancer (ALB)

| Attribute | Value |
|-----------|-------|
| Name | `ticker-alb` |
| Scheme | `internet-facing` |
| IP address type | `ipv4` |
| Subnets | `ticker-public-subnet-a`, `ticker-public-subnet-b` |
| Security group | `ticker-alb-sg` |

### 8.1 Listener

| Attribute | Value |
|-----------|-------|
| Port | `80` |
| Protocol | `HTTP` |
| Default action | Forward to `ticker-tg` |

### 8.2 Target Group

| Attribute | Value |
|-----------|-------|
| Name | `ticker-tg` |
| Target type | `ip` (required for Fargate `awsvpc` mode) |
| Protocol | `HTTP` |
| Port | `8080` |
| Health check path | `/actuator/health` |
| Health check interval | `30s` |
| Healthy threshold | `2` |
| Unhealthy threshold | `3` |

---

## 9. Terraform Module Structure

All infrastructure must be implemented as reusable Terraform modules under
the `terraform/` directory at the project root.

```
terraform/
├── main.tf           # Root module — wires all child modules together
├── variables.tf      # Input variables (region, account_id, env, etc.)
├── outputs.tf        # Root outputs (ALB DNS, ECR URL, Redis endpoint)
└── modules/
    ├── networking/   # VPC, subnets, IGW, NAT GW, route tables
    ├── security/     # All security groups
    ├── ecr/          # ECR repository
    ├── codecommit/   # CodeCommit repository
    ├── elasticache/  # ElastiCache subnet group + Redis cluster
    ├── ecs/          # ECS cluster, task definition, service
    └── alb/          # ALB, listener, target group
```

---

## 10. General Rules

- **No hard-coded credentials.** AWS credentials are supplied via environment
  variables or IAM roles — never written into Terraform files.
- **No public access to private resources.** ElastiCache and Fargate tasks must
  not be assigned public IPs or placed in public subnets.
- **Tagging.** Every resource must carry at minimum the tags:
  `Project = ticker`, `Environment = <env>`, `ManagedBy = terraform`.
- **State.** Terraform state must be stored in a remote backend (S3 + DynamoDB
  lock table). Local state is acceptable only during initial development.
- **Spec-first.** Every AWS resource must appear in this document before a
  corresponding Terraform resource block is written.
