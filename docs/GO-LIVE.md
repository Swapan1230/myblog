# Go live

This creates paid AWS resources. In us-east-1 they come to about $33 a month at the prices of December 2026, and a new AWS account gets up to $200 in credits. The domain is about $16 a year and credits may not cover it.

## 1. Prepare

1. Use your AWS account, or create one, and turn on multi-factor sign-in for it. **On the AWS Free plan, AWS closes the site after 6 months or when the credits run out, whichever comes first.** Change to the Paid plan before then to keep it online.
2. Buy `swapanbhowmik.com`, in Route 53 or anywhere else.
3. Install the [AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html), [OpenTofu](https://opentofu.org/docs/intro/install/), Docker, Java 25, Maven, Node 22 and `jq`.
4. Sign in on your computer with an administrator account: `aws login` or `aws configure sso`. Never paste AWS keys into a chat or a file in this repository.
5. Get the code: `git clone https://github.com/Swapan1230/myblog.git`, then `cd myblog`.

## 2. Create the site

```sh
cp infra/aws/terraform.tfvars.example infra/aws/terraform.tfvars   # then fill it in
scripts/setup-aws.sh
```

The script asks before it creates anything. If you bought the domain outside Route 53, enter the name servers it prints on that company's site. HTTPS starts working once the domain points to the server, which can take a few hours.

```sh
scripts/check-live.sh
```

## 3. Sign in

Read the admin password, then sign in as `swapan` at https://www.swapanbhowmik.com/admin:

```sh
aws ssm get-parameter --name /my-blog/admin-password --with-decryption --query Parameter.Value --output text
```

Write the home and About text under **Pages**, then publish a first post.

## 4. Start Jenkins

```sh
aws iam create-access-key --user-name my-blog-jenkins
cp jenkins/.env.example jenkins/.env   # then fill it in
docker compose -f jenkins/compose.yaml up --build --detach
```

Open http://localhost:8090. Jenkins finds new commits within 5 minutes and tests them. On `main` it then waits for you to press **Deploy**.

## Later

- **Go back to an older version:** `scripts/deploy.sh <commit>`, with the first 12 characters of the commit id. AWS keeps the last 5 versions.
- **Downtime:** each service stops for up to a minute while its new version starts, because one small server has no room for two copies.
- **Open a terminal on the server:** `aws ssm start-session --target <instance id>`. There is no SSH.
- **Backups:** AWS keeps one day of database backups. On the Paid plan, set `backup_days = 7` in `terraform.tfvars` and run `scripts/setup-aws.sh` again.
- **More servers:** the services share one server's network. A second server needs a load balancer, which adds about $16 a month or more.
- **Remove everything:** turn off `deletion_protection` in `infra/aws/database.tf`, apply it, then run `tofu destroy` in `infra/aws`. The database leaves a final snapshot, which costs a little until you delete it.
