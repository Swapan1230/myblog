import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useBlocker, useNavigate, useParams } from 'react-router';
import { api, fieldErrors } from '../api/client';
import { queries } from '../api/queries';
import type { Post } from '../api/types';
import { Field } from '../components/Field';
import { FormError } from '../components/FormError';
import { Markdown } from '../components/Markdown';
import { QueryState } from '../components/QueryState';

const POSTS = '/content/admin/posts';
const LEAVE_QUESTION = 'Leave without saving your changes?';

export function NewPost() {
  return <Editor />;
}

export function EditPost() {
  const { id = '' } = useParams();
  return (
    <QueryState query={useQuery(queries.anyPost(id))} loading="Loading the post…">
      {(post) => <Editor key={post.id} post={post} />}
    </QueryState>
  );
}

function Editor({ post }: { post?: Post }) {
  const client = useQueryClient();
  const navigate = useNavigate();
  const [title, setTitle] = useState(post?.title ?? '');
  const [summary, setSummary] = useState(post?.summary ?? '');
  const [tags, setTags] = useState(post?.tags.join(', ') ?? '');
  const [body, setBody] = useState(post?.body ?? '');
  const isPublished = Boolean(post?.publishedAt);

  const isDirty = useRef(false);
  // Set once the post exists, so a second try after a failed publish does not create it twice.
  const savedId = useRef(post?.id);
  useWarnBeforeLeaving(isDirty);

  function edit(set: (value: string) => void) {
    return (event: { target: { value: string } }) => {
      isDirty.current = true;
      set(event.target.value);
    };
  }

  async function showSaved(saved: Post) {
    isDirty.current = false;
    client.setQueryData(queries.anyPost(saved.id).queryKey, saved);
    await Promise.all([
      client.invalidateQueries({ queryKey: queries.allPosts().queryKey, exact: true }),
      client.invalidateQueries({ queryKey: ['posts'] }),
    ]);
    if (!post) navigate(`/admin/posts/${saved.id}`, { replace: true });
  }

  const save = useMutation({
    mutationFn: async (action: 'save' | 'publish' | 'unpublish') => {
      const draft = { title, summary, body, tags: tags.split(',') };
      const saved = savedId.current
        ? await api<Post>(`${POSTS}/${savedId.current}`, 'PUT', draft)
        : await api<Post>(POSTS, 'POST', draft);
      savedId.current = saved.id;
      if (action === 'save') return saved;
      return api<Post>(`${POSTS}/${saved.id}/${action}`, 'POST');
    },
    onSuccess: showSaved,
  });

  const remove = useMutation({
    mutationFn: () => api(`${POSTS}/${post!.id}`, 'DELETE'),
    onSuccess: async () => {
      isDirty.current = false;
      navigate('/admin');
      client.removeQueries({ queryKey: queries.anyPost(post!.id).queryKey });
      await client.invalidateQueries();
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    save.mutate('save');
  }

  const errors = fieldErrors(save.error);
  const tagError = Object.entries(errors).find(([name]) => name.startsWith('tags'))?.[1];
  const isBusy = save.isPending || remove.isPending;
  return (
    <>
      <h1>{post ? 'Edit post' : 'New post'}</h1>
      <form onSubmit={submit} noValidate>
        <Field label="Title" value={title} onChange={edit(setTitle)} maxLength={160} error={errors.title} />
        <Field
          label="Summary"
          hint="One sentence. It shows in lists and search results."
          value={summary}
          onChange={edit(setSummary)}
          maxLength={300}
          error={errors.summary}
        />
        <Field label="Tags" hint="Separate tags with commas." value={tags} onChange={edit(setTags)} error={tagError} />
        <div className="editor">
          <Field
            label="Post (Markdown)"
            multiline
            rows={20}
            value={body}
            onChange={edit(setBody)}
            error={errors.body}
          />
          <section aria-label="Preview" className="preview">
            {body ? <Markdown>{body}</Markdown> : <p className="muted">The preview shows here as you type.</p>}
          </section>
        </div>
        <FormError error={save.error ?? remove.error} />
        <div className="actions">
          {!isPublished && (
            <button type="button" disabled={isBusy} onClick={() => save.mutate('publish')}>
              Publish
            </button>
          )}
          <button type="submit" className={isPublished ? undefined : 'quiet'} disabled={isBusy}>
            {isPublished ? 'Save changes' : 'Save draft'}
          </button>
          {isPublished && (
            <button type="button" className="quiet" disabled={isBusy} onClick={() => save.mutate('unpublish')}>
              Unpublish
            </button>
          )}
          {post && (
            <button
              type="button"
              className="quiet danger"
              disabled={isBusy}
              onClick={() => window.confirm(`Delete "${post.title}" for good?`) && remove.mutate()}
            >
              Delete
            </button>
          )}
          {isPublished && <Link to={`/posts/${post!.slug}`}>View post</Link>}
          <span role="status">
            {save.isPending ? 'Saving…' : save.isSuccess ? (isPublished ? 'Saved. The post is live.' : 'Draft saved.') : ''}
          </span>
        </div>
      </form>
    </>
  );
}

function useWarnBeforeLeaving(isDirty: { current: boolean }) {
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) => isDirty.current && currentLocation.pathname !== nextLocation.pathname,
  );
  useEffect(() => {
    if (blocker.state !== 'blocked') return;
    if (window.confirm(LEAVE_QUESTION)) blocker.proceed();
    else blocker.reset();
  }, [blocker]);

  useEffect(() => {
    const warn = (event: BeforeUnloadEvent) => {
      if (isDirty.current) event.preventDefault();
    };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [isDirty]);
}
