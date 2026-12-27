import { useQuery } from '@tanstack/react-query';
import { useParams } from 'react-router';
import { ApiError } from '../api/client';
import { queries } from '../api/queries';
import { Comments } from '../components/Comments';
import { Markdown } from '../components/Markdown';
import { PostDate } from '../components/PostDate';
import { QueryState } from '../components/QueryState';
import { TagLinks } from '../components/TagLinks';
import { NotFoundPage } from './NotFoundPage';

export function PostPage() {
  const { slug = '' } = useParams();
  const query = useQuery(queries.post(slug));
  if (query.error instanceof ApiError && query.error.status === 404) return <NotFoundPage />;
  return (
    <div className="page">
      <QueryState query={query} loading="Loading the post…">
        {(post) => (
          <>
            <title>{`${post.title} · Swapan Bhowmik`}</title>
            <meta name="description" content={post.summary} />
            <article>
              <header className="post-header">
                <h1>{post.title}</h1>
                <p className="lead">{post.summary}</p>
                <PostDate value={post.publishedAt} />
                <TagLinks tags={post.tags} />
              </header>
              <Markdown>{post.body}</Markdown>
            </article>
            <Comments key={post.slug} postSlug={post.slug} />
          </>
        )}
      </QueryState>
    </div>
  );
}
