export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(message);
  }
}

const SESSION_ENDED = 'Your session ended. Sign in again in another tab, then come back and retry.';

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE';

/** Calls the API and turns its error format into an ApiError with a message that is ready to show. */
export async function api<T = void>(path: string, method: Method = 'GET', body?: unknown): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, "Can't reach the site. Check your connection and try again.");
  }
  const text = await response.text();
  if (!response.ok) {
    const problem = parse(text) as { detail?: string; fields?: Record<string, string> } | undefined;
    throw new ApiError(
      response.status,
      problem?.detail ?? (response.status === 401 ? SESSION_ENDED : 'Something went wrong. Try again in a minute.'),
      problem?.fields,
    );
  }
  return (text ? JSON.parse(text) : undefined) as T;
}

function parse(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return undefined;
  }
}

export function fieldErrors(error: Error | null): Record<string, string> {
  return error instanceof ApiError ? error.fields : {};
}
