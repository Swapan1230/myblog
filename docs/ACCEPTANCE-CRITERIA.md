# Acceptance criteria

| ID | Criterion | Checked by |
| --- | --- | --- |
| AC-01 | Visitors see published posts, newest first. Drafts are never visible. | `reading.feature` |
| AC-02 | A post opens at its own address, and unsafe HTML in it never runs. | `visitor.spec.ts` |
| AC-03 | Visitors can filter posts by tag and search them. | `reading.feature` |
| AC-04 | A comment stays hidden until the owner approves it. | `taking-part.feature`, `owner.spec.ts` |
| AC-05 | A contact message reaches the inbox, and only the owner can read it. | `taking-part.feature`, `running-the-site.feature` |
| AC-06 | Only the right password opens the admin area. Five wrong tries block that visitor for 15 minutes. | `running-the-site.feature`, `IdentityComponentTest` |
| AC-07 | The owner can draft, edit, publish, unpublish and delete posts. | `running-the-site.feature`, `owner.spec.ts` |
| AC-08 | The owner can change the home and About text without a deployment. | `running-the-site.feature` |
| AC-09 | The RSS feed and sitemap list published posts only. | `reading.feature` |
| AC-10 | Pages have no serious accessibility faults and fit a 375 px wide phone. | `visitor.spec.ts` |
| AC-11 | With 50 simultaneous users, 95% of public API calls finish within 300 ms and under 1% fail. | `public-api.js` |
| AC-12 | A change that fails any test cannot be deployed. A failed deployment rolls back. | `Jenkinsfile`, `my-blog deploy` |
| AC-13 | The site uses HTTPS, and swapanbhowmik.com redirects to www. | `check-live.sh` |
| AC-14 | The server stays within Oracle's Always Free limits. | `plan.tftest.hcl` |
| AC-15 | The databases are backed up every day outside the server, and a backup can be restored. | `my-blog backup`, `my-blog restore` |
| AC-16 | Each contact message is emailed to the owner, and a mail problem never loses one. | `MessageMailerTest` |
