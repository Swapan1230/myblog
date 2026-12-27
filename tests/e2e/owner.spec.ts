import { expect, test } from '@playwright/test';
import { signIn } from './owner';

test('AC-04, AC-07: a post goes from draft to discussion to deletion', async ({ page, browser }) => {
  const title = `Journey ${crypto.randomUUID().slice(0, 8)}`;
  await signIn(page);
  await page.getByRole('link', { name: 'Write a post' }).click();
  await page.getByLabel('Title').fill(title);
  await page.getByLabel('Summary').fill('Written by a test.');
  await page.getByLabel('Tags').fill('Test');
  await page.getByLabel('Post (Markdown)').fill('This is **important**.');
  await expect(page.getByRole('region', { name: 'Preview' }).locator('strong')).toHaveText('important');
  await page.getByRole('button', { name: 'Save draft' }).click();
  await expect(page.getByRole('heading', { name: 'Edit post' })).toBeVisible();

  const visitorContext = await browser.newContext();
  const visitor = await visitorContext.newPage();
  await visitor.goto('/posts');
  await expect(visitor.getByRole('heading', { level: 1 })).toBeVisible();
  await expect(visitor.getByRole('link', { name: title })).toHaveCount(0);

  await page.getByRole('button', { name: 'Publish' }).click();
  await expect(page.getByRole('link', { name: 'View post' })).toBeVisible();

  await visitor.reload();
  await visitor.getByRole('link', { name: title }).click();
  await visitor.getByLabel('Name').fill('Ada');
  await visitor.getByLabel('Comment', { exact: true }).fill('I agree.');
  await visitor.getByRole('button', { name: 'Send comment' }).click();
  await expect(visitor.getByText('once I approve it')).toBeVisible();

  await page.getByRole('link', { name: 'Comments' }).click();
  const comment = page.getByRole('listitem').filter({ hasText: title });
  await comment.getByRole('button', { name: 'Approve' }).click();
  await expect(comment).toHaveCount(0);

  await visitor.reload();
  await expect(visitor.getByText('I agree.')).toBeVisible();

  await page.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: 'Posts' }).click();
  await page.getByRole('link', { name: title }).click();
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'Delete' }).click();
  await expect(page.getByRole('heading', { name: 'Your posts' })).toBeVisible();
  await expect(page.getByRole('link', { name: title })).toHaveCount(0);

  await visitor.reload();
  await expect(visitor.getByRole('heading', { name: "There's nothing here" })).toBeVisible();
  await visitorContext.close();
});
