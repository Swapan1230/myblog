import { Link } from 'react-router';

export function NotFoundPage() {
  return (
    <div className="page">
      <title>Not found · Swapan Bhowmik</title>
      <meta name="robots" content="noindex" />
      <h1>There's nothing here</h1>
      <p>
        The page may have moved, or the address has a typo. <Link to="/posts">See all posts</Link>
      </p>
    </div>
  );
}
