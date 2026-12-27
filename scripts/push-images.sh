#!/usr/bin/env bash
# Uploads the built site to Amazon ECR as ARM images.
# Usage: scripts/push-images.sh TAG [--with-db-init]
set -euo pipefail
cd "$(dirname "$0")/.."

tag=${1:?Give a version tag, such as a commit id}
region=${AWS_REGION:-us-east-1}
account=$(aws sts get-caller-identity --query Account --output text)
registry="$account.dkr.ecr.$region.amazonaws.com"

aws ecr get-login-password --region "$region" | docker login --username AWS --password-stdin "$registry"

push() {
  local name=$1
  shift
  if aws ecr describe-images --region "$region" --repository-name "my-blog/$name" --image-ids "imageTag=$tag" >/dev/null 2>&1; then
    echo "$name:$tag is already uploaded."
    return
  fi
  docker buildx build --platform linux/arm64 --provenance=false --push --tag "$registry/my-blog/$name:$tag" "$@"
}

for service in identity-service content-service engagement-service; do
  push "$service" --build-arg "SERVICE=$service" backend
done
push web --file edge/Dockerfile .
if [[ "${2:-}" == "--with-db-init" ]]; then
  push db-init infra/db-init
fi
