locals {
  database = { DB_HOST = aws_db_instance.main.address }
  identity = { IDENTITY_URL = "http://127.0.0.1:8081" }

  # Containers share the server's network, so they reach each other on 127.0.0.1. The security group
  # opens only the web ports to the internet.
  services = {
    identity-service = {
      port = 8081
      environment = merge(local.database, {
        ADMIN_USERNAME = var.admin_username
      })
      secrets = {
        DB_PASSWORD     = aws_ssm_parameter.password["db-identity-password"].arn
        ADMIN_PASSWORD  = aws_ssm_parameter.password["admin-password"].arn
        JWT_PRIVATE_KEY = aws_ssm_parameter.session_key.arn
      }
    }
    content-service = {
      port = 8082
      environment = merge(local.database, local.identity, {
        SITE_URL = "https://www.${var.domain}"
      })
      secrets = { DB_PASSWORD = aws_ssm_parameter.password["db-content-password"].arn }
    }
    engagement-service = {
      port = 8083
      environment = merge(local.database, local.identity, {
        CONTENT_URL = "http://127.0.0.1:8082"
      })
      secrets = { DB_PASSWORD = aws_ssm_parameter.password["db-engagement-password"].arn }
    }
    web = {
      port = null
      environment = {
        CADDY_CONFIG        = "production"
        DOMAIN              = var.domain
        IDENTITY_UPSTREAM   = "127.0.0.1:8081"
        CONTENT_UPSTREAM    = "127.0.0.1:8082"
        ENGAGEMENT_UPSTREAM = "127.0.0.1:8083"
      }
      secrets = {}
    }
  }
}

resource "aws_ecr_repository" "app" {
  for_each             = toset(concat(keys(local.services), ["db-init"]))
  name                 = "my-blog/${each.key}"
  image_tag_mutability = "IMMUTABLE"
  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_lifecycle_policy" "app" {
  for_each   = aws_ecr_repository.app
  repository = each.value.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep the last 5 versions"
      selection    = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = 5 }
      action       = { type = "expire" }
    }]
  })
}

resource "aws_cloudwatch_log_group" "app" {
  name              = "/my-blog"
  retention_in_days = 14
}

resource "aws_iam_role" "task_start" {
  name               = "my-blog-task-start"
  assume_role_policy = data.aws_iam_policy_document.assume["ecs-tasks"].json
}

resource "aws_iam_role_policy_attachment" "task_start" {
  role       = aws_iam_role.task_start.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

data "aws_iam_policy_document" "read_secrets" {
  statement {
    actions   = ["ssm:GetParameters"]
    resources = concat(values(aws_ssm_parameter.password)[*].arn, [aws_ssm_parameter.session_key.arn])
  }
}

resource "aws_iam_role_policy" "read_secrets" {
  name   = "read-secrets"
  role   = aws_iam_role.task_start.id
  policy = data.aws_iam_policy_document.read_secrets.json
}

resource "aws_ecs_task_definition" "service" {
  for_each                 = local.services
  family                   = "my-blog-${each.key}"
  requires_compatibilities = ["EC2"]
  network_mode             = "host"
  execution_role_arn       = aws_iam_role.task_start.arn

  container_definitions = jsonencode([{
    name              = "app"
    image             = "${aws_ecr_repository.app[each.key].repository_url}:${var.image_tag}"
    essential         = true
    memoryReservation = each.value.port == null ? 48 : 280
    memory            = each.value.port == null ? 160 : 450

    environment = [
      for name, value in merge(each.value.environment, each.value.port == null ? {} : { PORT = tostring(each.value.port) }) :
      { name = name, value = value }
    ]
    secrets = [for name, arn in each.value.secrets : { name = name, valueFrom = arn }]

    healthCheck = {
      command = ["CMD-SHELL", each.value.port == null
        ? "wget -qO /dev/null http://127.0.0.1:2020/ || exit 1"
        : "wget -qO /dev/null http://127.0.0.1:${each.value.port}/actuator/health || exit 1"
      ]
      interval    = 10
      timeout     = 5
      retries     = 3
      startPeriod = each.value.port == null ? 10 : 120
    }

    mountPoints = each.value.port == null ? [{ sourceVolume = "certificates", containerPath = "/data" }] : []

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.app.name
        awslogs-region        = var.region
        awslogs-stream-prefix = each.key
      }
    }
  }])

  dynamic "volume" {
    for_each = each.value.port == null ? ["certificates"] : []
    content {
      name      = volume.value
      host_path = "/var/lib/my-blog/caddy"
    }
  }
}

resource "aws_ecs_service" "service" {
  for_each        = local.services
  name            = each.key
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.service[each.key].arn
  desired_count   = var.start_services ? 1 : 0
  launch_type     = "EC2"

  # Two copies cannot share a port on one server, so the old copy stops before the new one starts.
  deployment_minimum_healthy_percent = 0
  deployment_maximum_percent         = 100

  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }

  lifecycle {
    ignore_changes = [task_definition]
  }

  depends_on = [aws_instance.server, aws_iam_role_policy.read_secrets]
}

resource "aws_ecs_task_definition" "db_init" {
  family                   = "my-blog-db-init"
  requires_compatibilities = ["EC2"]
  network_mode             = "host"
  execution_role_arn       = aws_iam_role.task_start.arn

  container_definitions = jsonencode([{
    name      = "app"
    image     = "${aws_ecr_repository.app["db-init"].repository_url}:${var.image_tag}"
    essential = true
    memory    = 128
    environment = [
      { name = "PGHOST", value = aws_db_instance.main.address },
      { name = "PGUSER", value = aws_db_instance.main.username },
    ]
    secrets = [
      { name = "PGPASSWORD", valueFrom = aws_ssm_parameter.password["db-main-password"].arn },
      { name = "IDENTITY_DB_PASSWORD", valueFrom = aws_ssm_parameter.password["db-identity-password"].arn },
      { name = "CONTENT_DB_PASSWORD", valueFrom = aws_ssm_parameter.password["db-content-password"].arn },
      { name = "ENGAGEMENT_DB_PASSWORD", valueFrom = aws_ssm_parameter.password["db-engagement-password"].arn },
    ]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.app.name
        awslogs-region        = var.region
        awslogs-stream-prefix = "db-init"
      }
    }
  }])
}
