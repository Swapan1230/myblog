import { Link } from 'react-router';
import type { PostSummary } from '../api/types';
import { PostDate } from './PostDate';
import { TagLinks } from './TagLinks';

export function PostList({ posts }: { posts: PostSummary[] }) {
  return (
    <ol className="post-list">
      {posts.map((post) => (
        <li key={post.id}>
          <PostDate value={post.publishedAt} />
          <div>
            <h3>
              <Link to={`/posts/${post.slug}`}>{post.title}</Link>
            </h3>
            <p>{post.summary}</p>
            <TagLinks tags={post.tags} />
          </div>
        </li>
      ))}
    </ol>
  );
}
