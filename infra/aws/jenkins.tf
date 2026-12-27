# Jenkins can upload images and switch versions. It cannot read secrets or change anything else.

resource "aws_iam_user" "jenkins" {
  name = "my-blog-jenkins"
}

data "aws_iam_policy_document" "jenkins" {
  statement {
    actions   = ["ecr:GetAuthorizationToken", "ecs:DescribeTaskDefinition", "ecs:RegisterTaskDefinition"]
    resources = ["*"]
  }
  statement {
    actions = [
      "ecr:BatchCheckLayerAvailability",
      "ecr:BatchGetImage",
      "ecr:CompleteLayerUpload",
      "ecr:DescribeImages",
      "ecr:GetDownloadUrlForLayer",
      "ecr:InitiateLayerUpload",
      "ecr:PutImage",
      "ecr:UploadLayerPart",
    ]
    resources = values(aws_ecr_repository.app)[*].arn
  }
  statement {
    actions   = ["ecs:DescribeServices", "ecs:UpdateService"]
    resources = values(aws_ecs_service.service)[*].arn
  }
  statement {
    actions   = ["iam:PassRole"]
    resources = [aws_iam_role.task_start.arn]
  }
}

resource "aws_iam_user_policy" "jenkins" {
  name   = "deploy"
  user   = aws_iam_user.jenkins.name
  policy = data.aws_iam_policy_document.jenkins.json
}
