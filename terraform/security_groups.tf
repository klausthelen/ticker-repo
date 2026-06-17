# ── ALB Security Group ────────────────────────────────────────────────────────
resource "aws_security_group" "alb" {
  name        = "ticker-alb-sg"
  description = "Allow inbound HTTP from the internet to the ALB."
  vpc_id      = aws_vpc.ticker.id

  tags = {
    Name = "ticker-alb-sg"
  }
}

resource "aws_vpc_security_group_ingress_rule" "alb_http" {
  security_group_id = aws_security_group.alb.id
  description       = "Accept public HTTP traffic on port 80."
  from_port         = 80
  to_port           = 80
  ip_protocol       = "tcp"
  cidr_ipv4         = "0.0.0.0/0"
}

resource "aws_vpc_security_group_egress_rule" "alb_to_ec2" {
  security_group_id            = aws_security_group.alb.id
  description                  = "Forward requests to EC2 ECS instances on port 8080."
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
  referenced_security_group_id = aws_security_group.ec2.id
}

# ── EC2 ECS Instance Security Group ───────────────────────────────────────────
resource "aws_security_group" "ec2" {
  name        = "ticker-ec2-sg"
  description = "Allow inbound 8080 from ALB only; outbound to Redis and internet for ECR pulls."
  vpc_id      = aws_vpc.ticker.id

  tags = {
    Name = "ticker-ec2-sg"
  }
}

resource "aws_vpc_security_group_ingress_rule" "ec2_from_alb" {
  security_group_id            = aws_security_group.ec2.id
  description                  = "Accept traffic from ALB on port 8080 only."
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
  referenced_security_group_id = aws_security_group.alb.id
}

resource "aws_vpc_security_group_egress_rule" "ec2_to_redis" {
  security_group_id            = aws_security_group.ec2.id
  description                  = "Connect to ElastiCache Redis on port 6379."
  from_port                    = 6379
  to_port                      = 6379
  ip_protocol                  = "tcp"
  referenced_security_group_id = aws_security_group.redis.id
}

resource "aws_vpc_security_group_egress_rule" "ec2_to_internet_https" {
  security_group_id = aws_security_group.ec2.id
  description       = "Allow outbound HTTPS for ECR image pulls and AWS API calls."
  from_port         = 443
  to_port           = 443
  ip_protocol       = "tcp"
  cidr_ipv4         = "0.0.0.0/0"
}

# ── Redis Security Group ───────────────────────────────────────────────────────
resource "aws_security_group" "redis" {
  name        = "ticker-redis-sg"
  description = "Allow inbound 6379 from EC2 ECS instances only. No outbound rules."
  vpc_id      = aws_vpc.ticker.id

  tags = {
    Name = "ticker-redis-sg"
  }
}

resource "aws_vpc_security_group_ingress_rule" "redis_from_ec2" {
  security_group_id            = aws_security_group.redis.id
  description                  = "Accept Redis connections from EC2 ECS instances only."
  from_port                    = 6379
  to_port                      = 6379
  ip_protocol                  = "tcp"
  referenced_security_group_id = aws_security_group.ec2.id
}
