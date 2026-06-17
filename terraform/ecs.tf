data "aws_caller_identity" "current" {}

# ── ECS-Optimised AMI (latest, resolved at plan time) ─────────────────────────
data "aws_ssm_parameter" "ecs_ami" {
  name = "/aws/service/ecs/optimized-ami/amazon-linux-2/recommended/image_id"
}

# ── IAM Role for ECS Task Execution ──────────────────────────────────────────
resource "aws_iam_role" "ecs_task_execution" {
  name = "ticker-ecs-task-execution-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ecs-tasks.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_task_execution" {
  role       = aws_iam_role.ecs_task_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

# ── IAM Role for EC2 ECS Container Instances ─────────────────────────────────
resource "aws_iam_role" "ecs_instance" {
  name = "ticker-ecs-instance-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ec2.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_instance" {
  role       = aws_iam_role.ecs_instance.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonEC2ContainerServiceforEC2Role"
}

resource "aws_iam_instance_profile" "ecs_instance" {
  name = "ticker-ecs-instance-profile"
  role = aws_iam_role.ecs_instance.name
}

# ── CloudWatch Log Group ──────────────────────────────────────────────────────
resource "aws_cloudwatch_log_group" "ticker_app" {
  name              = "/ecs/ticker-app"
  retention_in_days = 7
}

# ── ECS Cluster ───────────────────────────────────────────────────────────────
resource "aws_ecs_cluster" "ticker" {
  name = "ticker-cluster"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

# ── Launch Template for EC2 t2.micro ECS Instances ───────────────────────────
resource "aws_launch_template" "ecs" {
  name_prefix   = "ticker-ecs-"
  image_id      = data.aws_ssm_parameter.ecs_ami.value
  instance_type = var.ec2_instance_type

  iam_instance_profile {
    name = aws_iam_instance_profile.ecs_instance.name
  }

  vpc_security_group_ids = [aws_security_group.ec2.id]

  # Registers the EC2 instance with the ECS cluster on launch.
  user_data = base64encode(<<-EOF
    #!/bin/bash
    echo ECS_CLUSTER=${aws_ecs_cluster.ticker.name} >> /etc/ecs/ecs.config
  EOF
  )

  tag_specifications {
    resource_type = "instance"
    tags = {
      Name        = "ticker-ecs-instance"
      Project     = "ticker"
      Environment = var.environment
      ManagedBy   = "terraform"
    }
  }
}

# ── Auto Scaling Group (1 t2.micro instance) ──────────────────────────────────
resource "aws_autoscaling_group" "ecs" {
  name                = "ticker-ecs-asg"
  desired_capacity    = var.ecs_desired_count
  min_size            = 0
  max_size            = 1
  vpc_zone_identifier = aws_subnet.public[*].id

  launch_template {
    id      = aws_launch_template.ecs.id
    version = "$Latest"
  }

  lifecycle {
    create_before_destroy = true
  }
}

# ── ECS Capacity Provider linked to the ASG ───────────────────────────────────
resource "aws_ecs_capacity_provider" "ec2" {
  name = "ticker-ec2-capacity-provider"

  auto_scaling_group_provider {
    auto_scaling_group_arn = aws_autoscaling_group.ecs.arn

    managed_scaling {
      status          = "ENABLED"
      target_capacity = 100
    }
  }
}

resource "aws_ecs_cluster_capacity_providers" "ticker" {
  cluster_name       = aws_ecs_cluster.ticker.name
  capacity_providers = [aws_ecs_capacity_provider.ec2.name]

  default_capacity_provider_strategy {
    capacity_provider = aws_ecs_capacity_provider.ec2.name
    weight            = 1
    base              = 1
  }
}

# ── ECS Task Definition (EC2 launch type, bridge networking) ─────────────────
resource "aws_ecs_task_definition" "ticker" {
  family             = "ticker-task"
  execution_role_arn = aws_iam_role.ecs_task_execution.arn

  # EC2 launch type uses bridge networking; host port 8080 → container port 8080.
  container_definitions = jsonencode([
    {
      name      = "ticker-app"
      image     = "${aws_ecr_repository.ticker_app.repository_url}:latest"
      essential = true
      memory    = 400

      portMappings = [
        {
          hostPort      = 8080
          containerPort = 8080
          protocol      = "tcp"
        }
      ]

      environment = [
        {
          name  = "SPRING_DATA_REDIS_HOST"
          value = aws_elasticache_cluster.ticker_redis.cache_nodes[0].address
        },
        {
          name  = "SPRING_DATA_REDIS_PORT"
          value = "6379"
        }
      ]

      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = aws_cloudwatch_log_group.ticker_app.name
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = "ecs"
        }
      }
    }
  ])
}

# ── ALB ───────────────────────────────────────────────────────────────────────
resource "aws_lb" "ticker" {
  name               = "ticker-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = aws_subnet.public[*].id
}

resource "aws_lb_target_group" "ticker" {
  name        = "ticker-tg"
  port        = 8080
  protocol    = "HTTP"
  vpc_id      = aws_vpc.ticker.id
  target_type = "instance"

  health_check {
    path                = "/actuator/health"
    protocol            = "HTTP"
    interval            = 30
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_lb_listener" "ticker_http" {
  load_balancer_arn = aws_lb.ticker.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.ticker.arn
  }
}

# ── ECS Service (EC2 launch type) ─────────────────────────────────────────────
resource "aws_ecs_service" "ticker" {
  name            = "ticker-service"
  cluster         = aws_ecs_cluster.ticker.id
  task_definition = aws_ecs_task_definition.ticker.arn
  desired_count   = var.ecs_desired_count

  capacity_provider_strategy {
    capacity_provider = aws_ecs_capacity_provider.ec2.name
    weight            = 1
    base              = 1
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.ticker.arn
    container_name   = "ticker-app"
    container_port   = 8080
  }

  depends_on = [
    aws_lb_listener.ticker_http,
    aws_iam_role_policy_attachment.ecs_task_execution,
    aws_ecs_cluster_capacity_providers.ticker
  ]
}
