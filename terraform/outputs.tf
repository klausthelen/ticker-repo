# ── CodeCommit ────────────────────────────────────────────────────────────────
output "codecommit_clone_url_https" {
  description = "HTTPS clone URL for the CodeCommit repository."
  value       = aws_codecommit_repository.ticker_repo.clone_url_http
}

output "codecommit_clone_url_ssh" {
  description = "SSH clone URL for the CodeCommit repository."
  value       = aws_codecommit_repository.ticker_repo.clone_url_ssh
}

# ── ECR ───────────────────────────────────────────────────────────────────────
output "ecr_repository_url" {
  description = "Full ECR repository URL used in Docker push/pull commands and ECS task definitions."
  value       = aws_ecr_repository.ticker_app.repository_url
}

# ── VPC ───────────────────────────────────────────────────────────────────────
output "vpc_id" {
  description = "ID of the Ticker VPC."
  value       = aws_vpc.ticker.id
}

output "public_subnet_ids" {
  description = "IDs of the two public subnets (used by the ALB)."
  value       = aws_subnet.public[*].id
}

output "private_subnet_ids" {
  description = "IDs of the two private subnets (used by Fargate and ElastiCache)."
  value       = aws_subnet.private[*].id
}


# ── ElastiCache ───────────────────────────────────────────────────────────────
output "redis_primary_endpoint" {
  description = "ElastiCache Redis primary endpoint address passed to Fargate as SPRING_DATA_REDIS_HOST."
  value       = aws_elasticache_cluster.ticker_redis.cache_nodes[0].address
}

# ── ECS / ALB ─────────────────────────────────────────────────────────────────
output "alb_dns_name" {
  description = "Public DNS name of the Application Load Balancer. Use this to reach the API."
  value       = aws_lb.ticker.dns_name
}

output "ecs_cluster_name" {
  description = "Name of the ECS cluster."
  value       = aws_ecs_cluster.ticker.name
}

output "ecs_service_name" {
  description = "Name of the ECS service running the Spring Boot application."
  value       = aws_ecs_service.ticker.name
}
