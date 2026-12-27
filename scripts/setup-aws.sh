#!/usr/bin/env bash
# Creates everything in AWS and puts the first version online. It costs money: see docs/GO-LIVE.md.
# Running it again is safe. It continues where it stopped.
set -euo pipefail
cd "$(dirname "$0")/.."

export AWS_REGION=${AWS_REGION:-us-east-1} AWS_PAGER=""
for tool in aws docker jq mvn npm tofu; do
  command -v "$tool" >/dev/null || { echo "Install $tool first." >&2; exit 1; }
done
[[ -f infra/aws/terraform.tfvars ]] || { echo "Copy infra/aws/terraform.tfvars.example to terraform.tfvars and fill it in." >&2; exit 1; }

account=$(aws sts get-caller-identity --query Account --output text)
read -r -p "Create the site in AWS account $account ($AWS_REGION)? Type yes: " answer
[[ "$answer" == "yes" ]] || exit 1

bucket="my-blog-state-$account"
if ! aws s3api head-bucket --bucket "$bucket" 2>/dev/null; then
  echo "Creating the bucket that remembers what was built"
  if [[ "$AWS_REGION" == "us-east-1" ]]; then
    aws s3api create-bucket --bucket "$bucket" >/dev/null
  else
    aws s3api create-bucket --bucket "$bucket" --create-bucket-configuration "LocationConstraint=$AWS_REGION" >/dev/null
  fi
  aws s3api put-bucket-versioning --bucket "$bucket" --versioning-configuration Status=Enabled
fi

apply() { tofu -chdir=infra/aws apply -auto-approve -var "region=$AWS_REGION" "$@"; }
tag=$(git rev-parse --short=12 HEAD)

tofu -chdir=infra/aws init -input=false -backend-config="bucket=$bucket" -backend-config="region=$AWS_REGION"

if [[ "$(aws ecs describe-services --cluster my-blog --services web --query 'services[0].runningCount' --output text 2>/dev/null)" =~ ^[1-9] ]]; then
  echo "The site is already running, so only the AWS settings are updated."
  tofu -chdir=infra/aws apply -var "region=$AWS_REGION"
  exit 0
fi

apply -target=aws_ecr_repository.app
scripts/build.sh --skip-tests
scripts/push-images.sh "$tag" --with-db-init
apply -var "image_tag=$tag" -var start_services=false

echo "Waiting for the server to join the cluster"
for _ in $(seq 60); do
  servers=$(aws ecs describe-clusters --clusters my-blog --query 'clusters[0].registeredContainerInstancesCount' --output text)
  [[ "$servers" != 0 ]] && break
  sleep 5
done
[[ "$servers" != 0 ]] || { echo "The server did not join the cluster within 5 minutes." >&2; exit 1; }

echo "Creating the databases"
task=$(aws ecs run-task --cluster my-blog --launch-type EC2 --task-definition my-blog-db-init --query 'tasks[0].taskArn' --output text)
aws ecs wait tasks-stopped --cluster my-blog --tasks "$task"
code=$(aws ecs describe-tasks --cluster my-blog --tasks "$task" --query 'tasks[0].containers[0].exitCode' --output text)
[[ "$code" == 0 ]] || { echo "Creating the databases failed. See the /my-blog logs in CloudWatch." >&2; exit 1; }

apply -var "image_tag=$tag"
aws ecs wait services-stable --cluster my-blog --services identity-service content-service engagement-service web
echo
echo "The site is running. If the domain is not from Route 53, enter the name servers above where you bought it."
echo "Then run: scripts/check-live.sh"
