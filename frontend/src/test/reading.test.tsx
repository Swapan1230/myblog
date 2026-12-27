import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderAt } from './renderAt';
import { problem, server } from './server';

test('home lists recent posts', async () => {
  renderAt('/');
  expect(await screen.findByRole('link', { name: 'Hello world' })).toHaveAttribute('href', '/posts/hello-world');
});

test('home says so when there are no posts', async () => {
  server.use(
    http.get('/api/content/posts', () => HttpResponse.json({ items: [], page: 0, pageCount: 0, total: 0 })),
  );
  renderAt('/');
  expect(await screen.findByText('The first post is on its way.')).toBeVisible();
});

test('a post never runs HTML or script links from its text', async () => {
  renderAt('/posts/hello-world');
  expect(await screen.findByRole('heading', { name: 'A heading' })).toBeVisible();
  expect(document.querySelector('article script')).toBeNull();
  expect(screen.getByText('bad link')).not.toHaveAttribute('href', expect.stringContaining('javascript'));
});

test('an unknown post shows the not-found page', async () => {
  server.use(http.get('/api/content/posts/gone', () => problem(404, 'There is no post here.')));
  renderAt('/posts/gone');
  expect(await screen.findByRole('heading', { name: "There's nothing here" })).toBeVisible();
});

test('searching puts the text in the address and asks the API for it', async () => {
  const searches: (string | null)[] = [];
  server.use(
    http.get('/api/content/posts', ({ request }) => {
      searches.push(new URL(request.url).searchParams.get('q'));
      return HttpResponse.json({ items: [], page: 0, pageCount: 0, total: 0 });
    }),
  );
  const router = renderAt('/posts');
  await userEvent.type(screen.getByLabelText('Search posts'), 'java{Enter}');
  expect(await screen.findByText(/Nothing matches/)).toBeVisible();
  expect(router.state.location.search).toBe('?q=java');
  expect(searches).toContain('java');
});
