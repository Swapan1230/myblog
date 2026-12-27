import type { UseQueryResult } from '@tanstack/react-query';
import type { ReactNode } from 'react';

interface Props<T> {
  query: UseQueryResult<T>;
  loading?: string;
  children: (data: T) => ReactNode;
}

/** Shows a query's data, or says that it is loading or failed. */
export function QueryState<T>({ query, loading = 'Loading…', children }: Props<T>) {
  if (query.data !== undefined) return children(query.data);
  if (query.isError) {
    return (
      <div className="notice" role="alert">
        <p>{query.error.message}</p>
        <button type="button" onClick={() => query.refetch()}>
          Try again
        </button>
      </div>
    );
  }
  return (
    <p className="muted" role="status">
      {loading}
    </p>
  );
}
