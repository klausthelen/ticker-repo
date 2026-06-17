# ── VPC ───────────────────────────────────────────────────────────────────────
resource "aws_vpc" "ticker" {
  cidr_block           = var.vpc_cidr
  enable_dns_hostnames = true
  enable_dns_support   = true

  tags = {
    Name = "ticker-vpc"
  }
}

# ── Public Subnets (ALB + EC2 ECS instances) ──────────────────────────────────
resource "aws_subnet" "public" {
  count = length(var.public_subnet_cidrs)

  vpc_id                  = aws_vpc.ticker.id
  cidr_block              = var.public_subnet_cidrs[count.index]
  availability_zone       = var.availability_zones[count.index]
  map_public_ip_on_launch = true

  tags = {
    Name = "ticker-public-subnet-${substr(var.availability_zones[count.index], -1, 1)}"
    Tier = "public"
  }
}

# ── Private Subnets (ElastiCache Redis only) ───────────────────────────────────
resource "aws_subnet" "private" {
  count = length(var.private_subnet_cidrs)

  vpc_id            = aws_vpc.ticker.id
  cidr_block        = var.private_subnet_cidrs[count.index]
  availability_zone = var.availability_zones[count.index]

  tags = {
    Name = "ticker-private-subnet-${substr(var.availability_zones[count.index], -1, 1)}"
    Tier = "private"
  }
}

# ── Internet Gateway ───────────────────────────────────────────────────────────
# EC2 instances in public subnets reach the internet (and ECR) via the IGW
# directly — no NAT Gateway required, keeping this free-tier compliant.
resource "aws_internet_gateway" "ticker" {
  vpc_id = aws_vpc.ticker.id

  tags = {
    Name = "ticker-igw"
  }
}

# ── Public Route Table → IGW ───────────────────────────────────────────────────
resource "aws_route_table" "public" {
  vpc_id = aws_vpc.ticker.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.ticker.id
  }

  tags = {
    Name = "ticker-public-rt"
  }
}

resource "aws_route_table_association" "public" {
  count = length(aws_subnet.public)

  subnet_id      = aws_subnet.public[count.index].id
  route_table_id = aws_route_table.public.id
}

# ── Private Route Table (local only — Redis needs no internet access) ──────────
resource "aws_route_table" "private" {
  vpc_id = aws_vpc.ticker.id

  tags = {
    Name = "ticker-private-rt"
  }
}

resource "aws_route_table_association" "private" {
  count = length(aws_subnet.private)

  subnet_id      = aws_subnet.private[count.index].id
  route_table_id = aws_route_table.private.id
}
