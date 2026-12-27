import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { queries } from '../api/queries';
import { PostDate } from '../components/PostDate';
import { QueryState } from '../components/QueryState';

export function PostsAdmin() {
  return (
    <>
      <div className="title-row">
        <h1>Your posts</h1>
        <Link className="button" to="/admin/posts/new">
          Write a post
        </Link>
      </div>
      <QueryState query={useQuery(queries.allPosts())}>
        {(posts) =>
          posts.length === 0 ? (
            <p>You have no posts yet. Write the first one.</p>
          ) : (
            <ul className="row-list">
              {posts.map((post) => (
                <li key={post.id}>
                  <Link to={`/admin/posts/${post.id}`}>{post.title}</Link>
                  <PostDate value={post.publishedAt} />
                </li>
              ))}
            </ul>
          )
        }
      </QueryState>
    </>
  );
}
