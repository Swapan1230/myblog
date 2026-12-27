import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../api/client';
import { queries } from '../api/queries';
import { FormError } from '../components/FormError';
import { PostDate } from '../components/PostDate';
import { QueryState } from '../components/QueryState';

export function MessagesAdmin() {
  const client = useQueryClient();
  const change = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'read' | 'delete' }) =>
      action === 'read'
        ? api(`/engagement/admin/messages/${id}/read`, 'POST')
        : api(`/engagement/admin/messages/${id}`, 'DELETE'),
    onSuccess: () => client.invalidateQueries({ queryKey: queries.messages().queryKey }),
  });

  return (
    <>
      <h1>Messages</h1>
      <FormError error={change.error} />
      <QueryState query={useQuery(queries.messages())}>
        {(messages) =>
          messages.length === 0 ? (
            <p>Your inbox is empty.</p>
          ) : (
            <ul className="comment-list">
              {messages.map((message) => (
                <li key={message.id}>
                  <p className="comment-by">
                    <strong>{message.name}</strong> <a href={`mailto:${message.email}`}>{message.email}</a>{' '}
                    <PostDate value={message.createdAt} /> {!message.read && <mark>New</mark>}
                  </p>
                  <p className="plain-text">{message.body}</p>
                  <div className="actions">
                    {!message.read && (
                      <button
                        type="button"
                        disabled={change.isPending}
                        onClick={() => change.mutate({ id: message.id, action: 'read' })}
                      >
                        Mark as read
                      </button>
                    )}
                    <button
                      type="button"
                      className="quiet danger"
                      disabled={change.isPending}
                      onClick={() =>
                        window.confirm(`Delete the message from ${message.name} for good?`) &&
                        change.mutate({ id: message.id, action: 'delete' })
                      }
                    >
                      Delete
                    </button>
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
