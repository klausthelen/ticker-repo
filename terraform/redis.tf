# ── ElastiCache Subnet Group ──────────────────────────────────────────────────
resource "aws_elasticache_subnet_group" "ticker" {
  name        = "ticker-redis-subnet-group"
  description = "Private subnets for the Ticker ElastiCache Redis cluster."
  subnet_ids  = aws_subnet.private[*].id
}

# ── ElastiCache Redis Cluster ─────────────────────────────────────────────────
resource "aws_elasticache_cluster" "ticker_redis" {
  cluster_id           = "ticker-redis"
  engine               = "redis"
  engine_version       = "7.1"
  node_type            = var.elasticache_node_type
  num_cache_nodes      = 1
  parameter_group_name = "default.redis7"
  port                 = 6379

  subnet_group_name  = aws_elasticache_subnet_group.ticker.name
  security_group_ids = [aws_security_group.redis.id]

  tags = {
    Name = "ticker-redis"
  }
}
