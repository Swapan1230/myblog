insert into posts (id, slug, title, summary, body, published_at, created_at, updated_at) values
('00000000-0000-4000-8000-000000000001', 'how-this-site-is-built', 'How this site is built',
 'Three small Java services, one React front end and one server that runs them all.',
$md$This site is a small set of parts that each do one job.

## The parts

| Part | Job |
| --- | --- |
| Identity service | Signs me in |
| Content service | Stores posts and pages |
| Engagement service | Handles comments and messages |
| Caddy | Serves the site and sends API calls to the right service |

Each service has its own database and its own login. If one breaks, the others keep working, so you can still read posts while comments are down.

## Why one server

A personal blog gets little traffic. One small server costs less than a load balancer alone, and the containers can move to more servers later.

```java
var post = posts.findPublished(slug)
        .orElseThrow(() -> ApiException.notFound("No post here."));
```
$md$, '2026-12-20T09:00:00Z', '2026-12-20T09:00:00Z', '2026-12-20T09:00:00Z'),
('00000000-0000-4000-8000-000000000002', 'four-kinds-of-tests', 'Four kinds of tests, and what each one catches',
 'Component, acceptance, end-to-end and performance tests each fail for a different reason.',
$md$Every change to this site passes through four sets of tests.

1. **Component tests** run one piece alone. They catch broken logic in seconds.
2. **Acceptance tests** are written in plain English and check the promises the site makes.
3. **End-to-end tests** click through a real browser.
4. **Performance tests** send 50 users at once and measure how long they wait.

When a test fails, its kind already tells me where to look.
$md$, '2026-12-22T09:00:00Z', '2026-12-22T09:00:00Z', '2026-12-22T09:00:00Z'),
('00000000-0000-4000-8000-000000000003', 'a-pipeline-that-says-no', 'A pipeline that says no',
 'The most useful thing a pipeline does is refuse to deploy.',
$md$A deployment here needs three things: every test passes, the change is on the main branch, and I press the button.

If the new version fails its health check, the server goes back to the old one without asking me.
$md$, '2026-12-24T09:00:00Z', '2026-12-24T09:00:00Z', '2026-12-24T09:00:00Z');

insert into post_tags (post_id, tag) values
('00000000-0000-4000-8000-000000000001', 'java'),
('00000000-0000-4000-8000-000000000001', 'aws'),
('00000000-0000-4000-8000-000000000002', 'testing'),
('00000000-0000-4000-8000-000000000003', 'jenkins'),
('00000000-0000-4000-8000-000000000003', 'testing');
