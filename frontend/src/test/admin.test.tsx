import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { expect, test, vi } from 'vitest';
import { renderAt } from './renderAt';
import { post, problem, server } from './server';

function asOwner() {
  server.use(
    http.get('/api/identity/me', () => HttpResponse.json({ username: 'swapan' })),
    http.get('/api/content/admin/posts', () => HttpResponse.json([post])),
    http.get('/api/content/admin/posts/p1', () => HttpResponse.json(post)),
  );
}

test('visitors get the sign-in form, and a wrong password is explained', async () => {
  server.use(http.post('/api/identity/sign-in', () => problem(401, "That username and password don't match.")));
  renderAt('/admin');
  await userEvent.type(await screen.findByLabelText('Username'), 'swapan');
  await userEvent.type(screen.getByLabelText('Password'), 'wrong');
  await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));
  expect(await screen.findByRole('alert')).toHaveTextContent("don't match");
});

test('publishing a new post saves it, then publishes it', async () => {
  asOwner();
  const calls: string[] = [];
  server.use(
    http.post('/api/content/admin/posts', () => {
      calls.push('create');
      return HttpResponse.json({ ...post, publishedAt: null }, { status: 201 });
    }),
    http.post('/api/content/admin/posts/p1/publish', () => {
      calls.push('publish');
      return HttpResponse.json(post);
    }),
  );
  const router = renderAt('/admin/posts/new');
  await userEvent.type(await screen.findByLabelText('Title'), 'Hello world');
  await userEvent.type(screen.getByLabelText('Post (Markdown)'), '# Preview me');
  expect(screen.getByRole('heading', { name: 'Preview me' })).toBeVisible();
  await userEvent.click(screen.getByRole('button', { name: 'Publish' }));
  await waitFor(() => expect(router.state.location.pathname).toBe('/admin/posts/p1'));
  expect(calls).toEqual(['create', 'publish']);
});

test('leaving with unsaved changes asks first', async () => {
  asOwner();
  const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false);
  const router = renderAt('/admin/posts/p1');
  await userEvent.type(await screen.findByLabelText('Title'), '!');
  await userEvent.click(screen.getByRole('link', { name: 'Comments' }));
  expect(confirm).toHaveBeenCalledOnce();
  expect(router.state.location.pathname).toBe('/admin/posts/p1');
});
