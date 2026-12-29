# Go live

The site runs on one Always Free server at Oracle Cloud. The server costs nothing. The DNS zone that AWS made for `swapanbhowmik.com` costs $0.50 a month, and the domain renews once a year.

## 1. Prepare

1. Create an [Oracle Cloud account](https://signup.cloud.oracle.com/). Oracle asks for a phone number and a credit card, and does not charge the card unless you upgrade. Choose the home region with care, because free servers exist only there.
2. Make a key on your computer, if you have none. It opens a terminal on the server:

   ```sh
   ssh-keygen -t ed25519
   cat ~/.ssh/id_ed25519.pub
   ```

   The second command shows the public key. Never share the file without `.pub`.

## 2. Create the server

1. On your computer, run `git archive --format=zip --output=oracle-server.zip HEAD:infra/oracle` in the project folder.
2. In Oracle's [Resource Manager](https://cloud.oracle.com/resourcemanager/stacks/create), choose **My configuration**, then **.Zip file**, and upload `oracle-server.zip`.
3. Paste the public key into `ssh_public_key`. Leave the other fields as they are.
4. Turn on **Run apply** and create the stack.

If it stops with **Out of host capacity**, Oracle has no free server left at that moment. Edit the stack, set `availability_domain` to 2 or 3, and apply again, or wait a few hours. Upgrading the account to Pay As You Go usually solves it, and the free limits stay free.

## 3. Let the server read the code

The repository is private, so the server makes its own key and waits until GitHub accepts it. Show the public half:

```sh
ssh ubuntu@<server_address> sudo cat /etc/my-blog/github-key.pub
```

Add it in the repository under [**Settings**, **Deploy keys**](https://github.com/Swapan1230/myblog/settings/keys). Leave **Allow write access** off. The server continues within a minute.

## 4. Point the domain to it

The finished job shows `server_address`. In the [Route 53 zone](https://console.aws.amazon.com/route53/v2/hostedzones) of `swapanbhowmik.com`, create two **A** records with that address: one with an empty name and one named `www`.

## 5. Check it

The server needs about 15 minutes to install and build the site. To follow it:

```sh
ssh ubuntu@swapanbhowmik.com tail -f /var/log/cloud-init-output.log
```

Then run `scripts/check-live.sh` on your computer. If HTTPS does not work 10 minutes after you made the records, run `sudo docker restart my-blog-web-1` on the server.

Sign in as `swapan` at https://www.swapanbhowmik.com/admin with this password:

```sh
ssh ubuntu@swapanbhowmik.com sudo my-blog password
```

Write the home and About text under **Pages**, then publish a first post.

## 6. Get contact messages by email

Messages are always saved in the admin area under **Messages**. To get them by email as well, make a [Google app password](https://myaccount.google.com/apppasswords), which needs 2-Step Verification on that Google account. Then run this with your Gmail address and paste the app password when it asks:

```sh
ssh -t ubuntu@swapanbhowmik.com sudo my-blog email <gmail address>
```

It sends you a test email first, and saves the password only if Gmail accepts it.

To stop the emails, delete the app password in your Google account.

## 7. Start Jenkins

```sh
ssh-keygen -t ed25519 -N "" -C jenkins -f jenkins/server_key
ssh ubuntu@swapanbhowmik.com "sudo my-blog allow-jenkins '$(cat jenkins/server_key.pub)'"
cp jenkins/.env.example jenkins/.env   # then fill it in
docker compose -f jenkins/compose.yaml up --build --detach
```

Open http://localhost:8090. Jenkins finds new commits within 5 minutes and tests them. On `main` it then waits for you to press **Deploy**. Its key can start a deployment and nothing else.

## Later

These run on the server, after `ssh ubuntu@swapanbhowmik.com`.

- **Go back to an older version:** `sudo my-blog deploy <commit>`.
- **Downtime:** the site stops for up to a minute while a new version starts.
- **Backups:** the databases are saved every day at 07:00 UTC, on the server and in the `my-blog-backups` bucket in Object Storage, which keeps 30 days. `sudo my-blog backup` makes one now.
- **Restore:** in the bucket, choose **Create Pre-Authenticated Request** for a backup, then run `sudo my-blog restore "<address>"`.
- **If Oracle takes the server back:** Oracle may do this when a free server stays under 20% use for 7 days. Apply the stack again, restore the newest backup, and change the two A records. A Pay As You Go account lowers this risk.
- **Sign in to Oracle at least once a month.** Oracle may close a free account that is not used for 30 days.
- **Keep the deploy key in GitHub.** Without it, the server cannot download new versions. A new server makes a new key.
- **Remove everything:** download the backups, empty the bucket, then choose **Destroy** on the stack.
