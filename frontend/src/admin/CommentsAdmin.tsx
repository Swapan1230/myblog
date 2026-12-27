import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api/client';
import { queries } from '../api/queries';
import type { CommentStatus } from '../api/types';
import { FormError } from '../components/FormError';
import { PostDate } from '../components/PostDate';
import { QueryState } from '../components/QueryState';

const VIEWS: { status: CommentStatus; label: string; empty: string }[] = [
  { status: 'PENDING', label: 'Waiting', empty: 'No comments are waiting for you.' },
  { status: 'APPROVED', label: 'Approved', empty: 'You have not approved any comments yet.' },
  { status: 'REJECTED', label: 'Rejected', empty: 'You have not rejected any comments.' },
];

export function CommentsAdmin() {
  const client = useQueryClient();
  const [view, setView] = useState(VIEWS[0]!);
  const comments = useQuery(queries.moderation(view.status));
  const decide = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'approve' | 'reject' }) =>
      api(`/engagement/admin/comments/${id}/${action}`, 'POST'),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: ['admin', 'comments'] }),
        client.invalidateQueries({ queryKey: ['comments'] }),
      ]),
  });

  return (
    <>
      <h1>Comments</h1>
      <div className="actions" role="group" aria-label="Show">
        {VIEWS.map((v) => (
          <button
            key={v.status}
            type="button"
            className="quiet"
            aria-pressed={v.status === view.status}
            onClick={() => setView(v)}
          >
            {v.label}
          </button>
        ))}
      </div>
      <FormError error={decide.error} />
      <QueryState query={comments}>
        {(list) =>
          list.length === 0 ? (
            <p>{view.empty}</p>
          ) : (
            <ul className="comment-list">
              {list.map((comment) => (
                <li key={comment.id}>
                  <p className="comment-by">
                    <strong>{comment.author}</strong> on{' '}
                    <Link to={`/posts/${comment.postSlug}`}>{comment.postTitle}</Link>{' '}
                    <PostDate value={comment.createdAt} />
                  </p>
                  <p className="plain-text">{comment.body}</p>
                  <div className="actions">
                    {comment.status !== 'APPROVED' && (
                      <button
                        type="button"
                        disabled={decide.isPending}
                        onClick={() => decide.mutate({ id: comment.id, action: 'approve' })}
                      >
                        Approve
                      </button>
                    )}
                    {comment.status !== 'REJECTED' && (
                      <button
                        type="button"
                        className="quiet"
                        disabled={decide.isPending}
                        onClick={() => decide.mutate({ id: comment.id, action: 'reject' })}
                      >
                        Reject
                      </button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )
        }
      </QueryState>
    </>
  );
}
