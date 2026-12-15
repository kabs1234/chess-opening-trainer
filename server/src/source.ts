const REQUEST_TIMEOUT_MILLISECONDS = 8_000;
const REQUEST_HEADERS = { 'User-Agent': 'opening-trainer-student-app/1.0' } as const;

export function fetchSource(url: URL): Promise<Response> {
  return fetch(url, {
    headers: REQUEST_HEADERS,
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MILLISECONDS),
  });
}

export function requireSuccess(response: Response): Response {
  if (!response.ok) throw new Error(`${response.url} answered ${response.status}`);
  return response;
}

export function readField(value: unknown, key: string): unknown {
  return typeof value === 'object' && value !== null ? Reflect.get(value, key) : undefined;
}

export function readFirst(value: unknown): unknown {
  return Array.isArray(value) ? value[0] : undefined;
}
