import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { publishPost } from './owner';

const UNSAFE_POST = [
  '## Wide things',
  '| one | two | three | four | five | six | seven | eight |',
  '|---|---|---|---|---|---|---|---|',
  '| a long cell | a long cell | a long cell | a long cell | a long cell | a long cell | a long cell | a long cell |',
  '',
  '```',
  'a line of code that is much too long to fit on the screen of a phone without scrolling sideways, on purpose',
  '```',
  '',
  '<img src="x" onerror="window.hacked = true"><script>window.hacked = true</script>',
].join('\n');

test('AC-02: a post opens from the list and never runs code from its text', async ({ page, request }) => {
  const title = `Unsafe ${crypto.randomUUID().slice(0, 8)}`;
  const post = await publishPost(request, title, UNSAFE_POST);
  try {
    await page.goto('/posts');
    await page.getByRole('link', { name: title }).click();
    await expect(page).toHaveURL(`/posts/${post.slug}`);
    await expect(page).toHaveTitle(`${title} · Swapan Bhowmik`);
    await expect(page.getByRole('heading', { name: 'Wide things' })).toBeVisible();
    expect(await page.evaluate(() => 'hacked' in window)).toBe(false);
    await expectNoSidewaysScroll(page);
    await expectAccessible(page);
  } finally {
    await post.remove();
  }
});

for (const path of ['/', '/posts', '/about', '/contact', '/admin', '/no-such-page']) {
  for (const colorScheme of ['light', 'dark'] as const) {
    test(`AC-10: ${path} is accessible and fits the screen in ${colorScheme} mode`, async ({ page }) => {
      await page.emulateMedia({ colorScheme });
      await page.goto(path);
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
      await expect(page.getByText('Loading')).toHaveCount(0);
      await expectNoSidewaysScroll(page);
      await expectAccessible(page);
    });
  }
}

test('AC-10: a keyboard user can skip the menu', async ({ page }) => {
  await page.goto('/about');
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Skip to content' })).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.locator('main')).toBeFocused();
});

async function expectNoSidewaysScroll(page: import('@playwright/test').Page) {
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(0);
}

async function expectAccessible(page: import('@playwright/test').Page) {
  const { violations } = await new AxeBuilder({ page }).analyze();
  const serious = violations.filter((v) => v.impact === 'serious' || v.impact === 'critical');
  expect(serious.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(', ')}`)).toEqual([]);
}
