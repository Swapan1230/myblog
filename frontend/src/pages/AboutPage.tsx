import { useQuery } from '@tanstack/react-query';
import { queries } from '../api/queries';
import { Markdown } from '../components/Markdown';
import { QueryState } from '../components/QueryState';

export function AboutPage() {
  return (
    <div className="page">
      <title>About · Swapan Bhowmik</title>
      <h1>About</h1>
      <QueryState query={useQuery(queries.page('about'))}>{(page) => <Markdown>{page.body}</Markdown>}</QueryState>
    </div>
  );
}
