import { useMutation, useQuery } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { api, fieldErrors } from '../api/client';
import { queries } from '../api/queries';
import { Field } from './Field';
import { FormError } from './FormError';
import { Honeypot } from './Honeypot';
import { PostDate } from './PostDate';
import { QueryState } from './QueryState';

export function Comments({ postSlug }: { postSlug: string }) {
  const comments = useQuery(queries.comments(postSlug));
  const send = useMutation({
    mutationFn: (comment: object) => api('/engagement/comments', 'POST', comment),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    send.mutate({ postSlug, ...Object.fromEntries(new FormData(event.currentTarget)) });
  }

  const errors = fieldErrors(send.error);
  return (
    <section className="comments" aria-labelledby="comments-title">
      <h2 id="comments-title">Comments</h2>
      <QueryState query={comments} loading="Loading comments…">
        {(list) =>
          list.length === 0 ? (
            <p className="muted">No comments yet. Yours can be the first.</p>
          ) : (
            <ol className="comment-list">
              {list.map((comment) => (
                <li key={comment.id}>
                  <p className="comment-by">
                    <strong>{comment.author}</strong> <PostDate value={comment.createdAt} />
                  </p>
                  <p className="plain-text">{comment.body}</p>
                </li>
              ))}
            </ol>
          )
        }
      </QueryState>

      {send.isSuccess ? (
        <p className="notice" role="status">
          Thanks. Your comment will show here once I approve it.
        </p>
      ) : (
        <form onSubmit={submit} noValidate>
          <h3>Add a comment</h3>
          <Field label="Name" name="author" autoComplete="name" maxLength={80} required error={errors.author} />
          <Field label="Comment" name="body" multiline rows={4} maxLength={3000} required error={errors.body} />
          <Honeypot />
          <FormError error={send.error} />
          <button type="submit" disabled={send.isPending}>
            {send.isPending ? 'Sending…' : 'Send comment'}
          </button>
        </form>
      )}
    </section>
  );
}
