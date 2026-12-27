import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderAt } from './renderAt';
import { problem, server } from './server';

test('a sent comment is confirmed and waits for approval', async () => {
  let sent: unknown;
  server.use(
    http.post('/api/engagement/comments', async ({ request }) => {
      sent = await request.json();
      return new HttpResponse(null, { status: 202 });
    }),
  );
  renderAt('/posts/hello-world');
  await userEvent.type(await screen.findByLabelText('Name'), 'Ada');
  await userEvent.type(screen.getByLabelText('Comment'), 'Nice');
  await userEvent.click(screen.getByRole('button', { name: 'Send comment' }));
  expect(await screen.findByText(/once I approve it/)).toBeVisible();
  expect(sent).toEqual({ postSlug: 'hello-world', author: 'Ada', body: 'Nice', website: '' });
});

test('the contact form shows each problem beside its field and keeps the text', async () => {
  server.use(
    http.post('/api/engagement/messages', () =>
      problem(400, 'Some fields need another look.', { email: 'That email address looks incomplete' }),
    ),
  );
  renderAt('/contact');
  await userEvent.type(screen.getByLabelText('Email'), 'ada');
  await userEvent.click(screen.getByRole('button', { name: 'Send message' }));
  expect(await screen.findByText('That email address looks incomplete')).toBeVisible();
  expect(screen.getByLabelText('Email')).toBeInvalid();
  expect(screen.getByLabelText('Email')).toHaveValue('ada');
});
