import type { APIRequestContext, Page } from '@playwright/test';

const username = process.env.ADMIN_USERNAME ?? 'swapan';
const password = process.env.ADMIN_PASSWORD ?? 'local-only-password';

export async function signIn(page: Page) {
  await page.goto('/admin');
  await page.getByLabel('Username').fill(username);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await page.getByRole('heading', { name: 'Your posts' }).waitFor();
}

/** Publishes a post through the API, for tests that only need one to exist. */
export async function publishPost(request: APIRequestContext, title: string, body: string) {
  const ok = async (call: ReturnType<APIRequestContext['post']>) => {
    const response = await call;
    if (!response.ok()) throw new Error(`${response.url()} answered ${response.status()}`);
    return response;
  };
  await ok(request.post('/api/identity/sign-in', { data: { username, password } }));
  const created = await ok(
    request.post('/api/content/admin/posts', { data: { title, summary: 'Made by a test.', body, tags: ['test'] } }),
  );
  const { id, slug } = (await created.json()) as { id: string; slug: string };
  await ok(request.post(`/api/content/admin/posts/${id}/publish`));
  return { slug, remove: () => ok(request.delete(`/api/content/admin/posts/${id}`)) };
}
