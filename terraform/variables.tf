variable "aws_region" {
  description = "AWS region where all resources will be provisioned."
  type        = string
  default     = "us-east-1"
}

variable "environment" {
  description = "Deployment environment name (e.g. dev, staging, prod). Used for tagging and resource naming."
  type        = string
  default     = "dev"
}

variable "vpc_cidr" {
  description = "CIDR block for the Ticker VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for the two public subnets (one per Availability Zone). Used by the ALB."
  type        = list(string)
  default     = ["10.0.1.0/24", "10.0.2.0/24"]
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for the two private subnets (one per Availability Zone). Used by Fargate and ElastiCache."
  type        = list(string)
  default     = ["10.0.3.0/24", "10.0.4.0/24"]
}

variable "availability_zones" {
  description = "Ordered list of Availability Zones to use. Must contain exactly two entries."
  type        = list(string)
  default     = ["us-east-1a", "us-east-1b"]
}

variable "codecommit_repo_name" {
  description = "Name of the AWS CodeCommit repository."
  type        = string
  default     = "ticker-ai-agent-repo"
}

variable "ecr_repo_name" {
  description = "Name of the Amazon ECR repository for the Spring Boot application image."
  type        = string
  default     = "ticker-spring-app"
}

variable "elasticache_node_type" {
  description = "ElastiCache node type for the Redis cluster. Free tier: cache.t2.micro (750 hrs/month for 12 months)."
  type        = string
  default     = "cache.t2.micro"
}

variable "ec2_instance_type" {
  description = "EC2 instance type for ECS container instances. Free tier: t2.micro (750 hrs/month for 12 months)."
  type        = string
  default     = "t2.micro"
}

variable "ecs_desired_count" {
  description = "Number of ECS task instances to run. Keep at 1 to stay within free tier."
  type        = number
  default     = 1
}
