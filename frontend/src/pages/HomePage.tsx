import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { queries } from '../api/queries';
import photo from '../assets/swapan-bhowmik.jpg';
import { Markdown } from '../components/Markdown';
import { PostList } from '../components/PostList';
import { QueryState } from '../components/QueryState';
import { StitchedRiver } from '../components/StitchedRiver';

const RECENT = 5;

export function HomePage() {
  const intro = useQuery(queries.page('home'));
  const posts = useQuery(queries.posts({ size: RECENT }));
  return (
    <>
      <title>Swapan Bhowmik</title>
      <meta name="description" content="The personal site and blog of Swapan Bhowmik." />
      <section className="hero">
        <div className="hero-text">
          <h1>Swapan Bhowmik</h1>
          <img className="portrait" src={photo} alt="Portrait of Swapan Bhowmik" width={352} height={352} />
          {intro.data && <Markdown>{intro.data.body}</Markdown>}
          <p className="hero-links">
            <Link className="button" to="/posts">
              Read the posts
            </Link>
            <Link to="/about">About me</Link>
          </p>
        </div>
        <StitchedRiver />
      </section>
      <section className="page" aria-labelledby="recent">
        <h2 id="recent">Recent posts</h2>
        <QueryState query={posts} loading="Loading posts…">
          {(page) =>
            page.total === 0 ? (
              <p>The first post is on its way.</p>
            ) : (
              <>
                <PostList posts={page.items} />
                {page.total > page.items.length && (
                  <p>
                    <Link to="/posts">See all {page.total} posts</Link>
                  </p>
                )}
              </>
            )
          }
        </QueryState>
      </section>
    </>
  );
}
