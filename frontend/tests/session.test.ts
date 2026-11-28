import { expect, it } from 'vitest';
import { createSessionClient, SessionChanged } from '../src/api/client/session';

const origin = 'http://localhost';
const token = (value: string) => Response.json({ headerName: 'X-CSRF-TOKEN', token: value });
function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((done) => { resolve = done; });
  return { promise, resolve };
}

it('shares first initialization, rotates after login, and gates simultaneous writes', async () => {
  const requests: Request[] = [];
  const ready = deferred<Response>();
  const started = deferred<void>();
  const client = createSessionClient(async (input) => {
    const request = input as Request;
    requests.push(request);
    if (request.url.endsWith('/csrf')) {
      if (requests.length === 1) return token('anonymous');
      started.resolve();
      return ready.promise;
    }
    return Response.json({});
  }, undefined, origin);

  await Promise.all([client.initialize(), client.initialize()]);
  expect(requests).toHaveLength(1);
  const login = client.login({ email: 'demo@example.invalid', password: 'example-only' });
  await started.promise;
  const writes = [1, 2].map(() => client.api.PATCH('/api/v1/me', { body: { name: 'Demo', rowVersion: '0' } }));
  expect(requests).toHaveLength(3);
  ready.resolve(token('authenticated'));
  await Promise.all([login, ...writes]);
  expect(requests.map((r) => r.headers.get('X-CSRF-TOKEN'))).toEqual([
    null, 'anonymous', null, 'authenticated', 'authenticated',
  ]);
});

it('discards a late token from an old generation', async () => {
  const response = deferred<Response>();
  let count = 0;
  const client = createSessionClient(async () => ++count === 1 ? response.promise : token('fresh'), undefined, origin);
  const previous = client.initialize();
  await Promise.resolve();
  client.clear();
  expect((await client.initialize()).token).toBe('fresh');
  response.resolve(token('stale'));
  await expect(previous).rejects.toBeInstanceOf(SessionChanged);
  expect((await client.initialize()).token).toBe('fresh');
});

it('does not replay forbidden writes and clears the session on unauthorized responses', async () => {
  let expired = 0;
  let writes = 0;
  const client = createSessionClient(async (input) => {
    const request = input as Request;
    if (request.url.endsWith('/csrf')) return token('current');
    if (request.method === 'PATCH') writes += 1;
    return Response.json({}, { status: request.method === 'PATCH' ? 403 : 401 });
  }, () => { expired += 1; }, origin);
  const denied = await client.api.PATCH('/api/v1/me', { body: { name: 'Demo', rowVersion: '0' } });
  expect(denied.response.status).toBe(403);
  expect(writes).toBe(1);
  expect(expired).toBe(0);
  expect((await client.api.GET('/api/v1/me')).response.status).toBe(401);
  expect(expired).toBe(1);
});

it('does not dispatch writes when initialization fails and allows a later manual retry', async () => {
  let initializationCount = 0;
  let writes = 0;
  const client = createSessionClient(async (input) => {
    const request = input as Request;
    if (request.url.endsWith('/csrf')) {
      if (++initializationCount === 1) return Response.json({}, { status: 500 });
      return token('ready');
    }
    writes += 1;
    expect(request.headers.get('X-CSRF-TOKEN')).toBe('ready');
    return Response.json({});
  }, undefined, origin);

  const edit = () => client.api.PATCH('/api/v1/me', { body: { name: 'Demo', rowVersion: '0' } });
  await expect(edit()).rejects.toThrow();
  expect(writes).toBe(0);
  await edit();
  expect(writes).toBe(1);
  expect(initializationCount).toBe(2);
});

it('uses the current token for logout then initializes a fresh session on demand', async () => {
  let tokenCount = 0;
  let cleared = 0;
  const client = createSessionClient(async (input) => {
    const request = input as Request;
    if (request.url.endsWith('/csrf')) return token(String(++tokenCount));
    expect(request.url).toMatch(/\/logout$/);
    expect(request.headers.get('X-CSRF-TOKEN')).toBe('1');
    return new Response(null, { status: 204 });
  }, () => { cleared += 1; }, origin);
  await client.initialize();
  await client.logout();
  expect(cleared).toBe(1);
  expect((await client.initialize()).token).toBe('2');
});
