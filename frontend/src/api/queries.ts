import { keepPreviousData, queryOptions } from '@tanstack/react-query';
import { api } from './client';
import type {
  CommentStatus,
  Message,
  ModeratedComment,
  Page,
  PageName,
  Post,
  PostPage,
  PostSummary,
  TagCount,
  VisibleComment,
} from './types';

export interface PostSearch {
  q?: string;
  tag?: string;
  page?: number;
  size?: number;
}

export const queries = {
  posts: ({ q = '', tag = '', page = 0, size = 10 }: PostSearch = {}) =>
    queryOptions({
      queryKey: ['posts', { q, tag, page, size }],
      queryFn: () =>
        api<PostPage>(`/content/posts?${new URLSearchParams({ q, tag, page: `${page}`, size: `${size}` })}`),
      placeholderData: keepPreviousData,
    }),
  post: (slug: string) =>
    queryOptions({
      queryKey: ['posts', slug],
      queryFn: () => api<Post>(`/content/posts/${encodeURIComponent(slug)}`),
    }),
  tags: () => queryOptions({ queryKey: ['posts', 'tags'], queryFn: () => api<TagCount[]>('/content/tags') }),
  page: (name: PageName) =>
    queryOptions({ queryKey: ['pages', name], queryFn: () => api<Page>(`/content/pages/${name}`) }),
  comments: (postSlug: string) =>
    queryOptions({
      queryKey: ['comments', postSlug],
      queryFn: () => api<VisibleComment[]>(`/engagement/comments?${new URLSearchParams({ postSlug })}`),
    }),

  owner: () =>
    queryOptions({ queryKey: ['admin', 'owner'], queryFn: () => api<{ username: string }>('/identity/me') }),
  allPosts: () =>
    queryOptions({ queryKey: ['admin', 'posts'], queryFn: () => api<PostSummary[]>('/content/admin/posts') }),
  anyPost: (id: string) =>
    queryOptions({ queryKey: ['admin', 'posts', id], queryFn: () => api<Post>(`/content/admin/posts/${id}`) }),
  moderation: (status: CommentStatus) =>
    queryOptions({
      queryKey: ['admin', 'comments', status],
      queryFn: () => api<ModeratedComment[]>(`/engagement/admin/comments?status=${status}`),
    }),
  messages: () =>
    queryOptions({ queryKey: ['admin', 'messages'], queryFn: () => api<Message[]>('/engagement/admin/messages') }),
};
