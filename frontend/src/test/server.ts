import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import type { Post } from '../api/types';

export const post: Post = {
  id: 'p1',
  slug: 'hello-world',
  title: 'Hello world',
  summary: 'The first one.',
  body: '## A heading\n\n<script>window.hacked = true</script>\n\n[bad link](javascript:alert(1))',
  tags: ['java'],
  publishedAt: '2026-12-20T12:00:00Z',
  updatedAt: '2026-12-20T12:00:00Z',
};

export const server = setupServer(
  http.get('/api/content/posts', () => HttpResponse.json({ items: [post], page: 0, pageCount: 1, total: 1 })),
  http.get('/api/content/posts/hello-world', () => HttpResponse.json(post)),
  http.get('/api/content/tags', () => HttpResponse.json([{ tag: 'java', posts: 1 }])),
  http.get('/api/content/pages/:name', ({ params }) => HttpResponse.json({ name: params.name, body: 'Some words.' })),
  http.get('/api/engagement/comments', () => HttpResponse.json([])),
  http.get('/api/identity/me', () => problem(401, 'Sign in first.')),
);

export function problem(status: number, detail: string, fields?: Record<string, string>) {
  return HttpResponse.json({ detail, fields }, { status });
}
