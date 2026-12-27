import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { NavLink, Outlet } from 'react-router';
import { api, ApiError } from '../api/client';
import { queries } from '../api/queries';
import { QueryState } from '../components/QueryState';
import { SignIn } from './SignIn';

export function AdminLayout() {
  const client = useQueryClient();
  const owner = useQuery(queries.owner());
  const signOut = useMutation({
    mutationFn: () => api('/identity/sign-out', 'POST'),
    onSuccess: () => client.resetQueries({ queryKey: ['admin'] }),
  });

  if (owner.error instanceof ApiError && owner.error.status === 401) return <SignIn />;
  return (
    <div className="page page-wide">
      <title>Admin · Swapan Bhowmik</title>
      <meta name="robots" content="noindex" />
      <QueryState query={owner}>
        {() => (
          <>
            <div className="admin-bar">
              <nav aria-label="Admin">
                <NavLink to="/admin" end>
                  Posts
                </NavLink>
                <NavLink to="/admin/comments">Comments</NavLink>
                <NavLink to="/admin/messages">Messages</NavLink>
                <NavLink to="/admin/pages">Pages</NavLink>
              </nav>
              <button type="button" className="quiet" onClick={() => signOut.mutate()} disabled={signOut.isPending}>
                Sign out
              </button>
            </div>
            <Outlet />
          </>
        )}
      </QueryState>
    </div>
  );
}
