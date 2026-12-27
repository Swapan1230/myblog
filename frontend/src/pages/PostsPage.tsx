import { useQuery } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { queries } from '../api/queries';
import { PostList } from '../components/PostList';
import { QueryState } from '../components/QueryState';

export function PostsPage() {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') ?? '';
  const tag = params.get('tag') ?? '';
  const page = Math.max(1, Number.parseInt(params.get('page') ?? '1', 10) || 1);
  const posts = useQuery(queries.posts({ q, tag, page: page - 1 }));
  const tags = useQuery(queries.tags());

  function link(change: Record<string, string>) {
    const next = new URLSearchParams(Object.entries({ q, tag, ...change }).filter(([, value]) => value));
    return `/posts${next.size ? `?${next}` : ''}`;
  }

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = String(new FormData(event.currentTarget).get('q')).trim();
    setParams(Object.entries({ q: text, tag }).filter(([, value]) => value) as [string, string][]);
  }

  return (
    <div className="page">
      <title>Posts · Swapan Bhowmik</title>
      <h1>Posts</h1>
      <div className="filters">
        <form role="search" onSubmit={search}>
          <label htmlFor="search">Search posts</label>
          <div className="search-row">
            <input key={q} id="search" name="q" type="search" defaultValue={q} />
            <button type="submit">Search</button>
          </div>
        </form>
        {tags.data && tags.data.length > 0 && (
          <nav aria-label="Filter by tag">
            <ul className="tags">
              <li>
                <Link to={link({ tag: '' })} aria-current={tag === '' ? 'true' : undefined}>
                  All
                </Link>
              </li>
              {tags.data.map((t) => (
                <li key={t.tag}>
                  <Link to={link({ tag: t.tag })} aria-current={tag === t.tag ? 'true' : undefined}>
                    {t.tag} ({t.posts})
                  </Link>
                </li>
              ))}
            </ul>
          </nav>
        )}
      </div>
      <h2 className="visually-hidden">Results</h2>
      <QueryState query={posts} loading="Loading posts…">
        {(result) =>
          result.items.length === 0 ? (
            <p role="status">
              {q || tag || page > 1 ? (
                <>
                  Nothing matches. <Link to="/posts">Show every post</Link>
                </>
              ) : (
                'The first post is on its way.'
              )}
            </p>
          ) : (
            <>
              <PostList posts={result.items} />
              {result.pageCount > 1 && (
                <nav className="pager" aria-label="Pages">
                  {page > 1 && <Link to={link({ page: `${page - 1}` })}>Newer posts</Link>}
                  <span>
                    Page {page} of {result.pageCount}
                  </span>
                  {page < result.pageCount && <Link to={link({ page: `${page + 1}` })}>Older posts</Link>}
                </nav>
              )}
            </>
          )
        }
      </QueryState>
    </div>
  );
}
