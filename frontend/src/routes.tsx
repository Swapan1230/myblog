import type { RouteObject } from 'react-router';
import { ErrorPage } from './components/ErrorPage';
import { SiteLayout } from './components/SiteLayout';
import { AboutPage } from './pages/AboutPage';
import { ContactPage } from './pages/ContactPage';
import { HomePage } from './pages/HomePage';
import { NotFoundPage } from './pages/NotFoundPage';
import { PostPage } from './pages/PostPage';
import { PostsPage } from './pages/PostsPage';

export const routes: RouteObject[] = [
  {
    element: <SiteLayout />,
    errorElement: <ErrorPage />,
    HydrateFallback: () => null,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'posts', element: <PostsPage /> },
      { path: 'posts/:slug', element: <PostPage /> },
      { path: 'about', element: <AboutPage /> },
      { path: 'contact', element: <ContactPage /> },
      {
        path: 'admin',
        // Visitors never download the admin area.
        lazy: async () => ({ Component: (await import('./admin/AdminLayout')).AdminLayout }),
        children: [
          { index: true, lazy: async () => ({ Component: (await import('./admin/PostsAdmin')).PostsAdmin }) },
          { path: 'posts/new', lazy: async () => ({ Component: (await import('./admin/PostEditor')).NewPost }) },
          { path: 'posts/:id', lazy: async () => ({ Component: (await import('./admin/PostEditor')).EditPost }) },
          { path: 'comments', lazy: async () => ({ Component: (await import('./admin/CommentsAdmin')).CommentsAdmin }) },
          { path: 'messages', lazy: async () => ({ Component: (await import('./admin/MessagesAdmin')).MessagesAdmin }) },
          { path: 'pages', lazy: async () => ({ Component: (await import('./admin/PagesAdmin')).PagesAdmin }) },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
];
