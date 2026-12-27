#!/usr/bin/env bash
# Switches the running site to an uploaded version, one service at a time.
# ECS goes back to the old version by itself if the new one is unhealthy. This script then stops and fails.
# Usage: scripts/deploy.sh TAG
set -euo pipefail

tag=${1:?Give the version tag to deploy}
export AWS_REGION=${AWS_REGION:-us-east-1} AWS_PAGER=""
cluster=my-blog

for service in identity-service content-service engagement-service web; do
  echo "Deploying $service $tag"
  definition=$(aws ecs describe-task-definition --task-definition "my-blog-$service" --query taskDefinition --output json |
    jq --arg tag "$tag" '
      .containerDefinitions[0].image |= sub(":[^:/]+$"; ":" + $tag)
      | {family, networkMode, executionRoleArn, requiresCompatibilities, volumes, containerDefinitions}')
  new=$(aws ecs register-task-definition --cli-input-json "$definition" --query taskDefinition.taskDefinitionArn --output text)
  aws ecs update-service --cluster "$cluster" --service "$service" --task-definition "$new" >/dev/null
  aws ecs wait services-stable --cluster "$cluster" --services "$service"

  # A rollback also ends in a stable service, so check which version is running.
  running=$(aws ecs describe-services --cluster "$cluster" --services "$service" \
    --query 'services[0].deployments[?status==`PRIMARY`].taskDefinition' --output text)
  if [[ "$running" != "$new" ]]; then
    echo "$service $tag was unhealthy, so AWS went back to the old version. See the /my-blog logs in CloudWatch." >&2
    exit 1
  fi
done
echo "Version $tag is live."
