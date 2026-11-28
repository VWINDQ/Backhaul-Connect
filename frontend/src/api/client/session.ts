import createClient from 'openapi-fetch';
import type { components, paths } from '../generated/phase5';

type Csrf = components['schemas']['Csrf'];

export class SessionChanged extends Error {}

export function createSessionClient(fetcher: typeof fetch = fetch, onExpired = () => {}, baseUrl = location.origin) {
  let generation = 0;
  let csrf: Csrf | undefined;
  let initializing: Promise<Csrf> | undefined;
  let transition: Promise<unknown> | undefined;
  let writes = 0;
  const defaultInit = { credentials: 'same-origin', cache: 'no-store', baseUrl } as const;
  const transport = createClient<paths>({ ...defaultInit, fetch: fetcher });

  function clear() {
    generation += 1;
    csrf = undefined;
    initializing = undefined;
  }

  function initialize(): Promise<Csrf> {
    if (csrf) return Promise.resolve(csrf);
    if (initializing) return initializing;
    const started = generation;
    const task = Promise.resolve().then(async () => {
      const result = await transport.GET('/api/v1/auth/csrf');
      if (started !== generation) throw new SessionChanged();
      if (!result.data?.headerName || !result.data.token) throw new Error('ไม่สามารถเริ่มต้น CSRF ได้');
      csrf = result.data;
      return csrf;
    });
    initializing = task;
    const release = () => {
      if (initializing === task) initializing = undefined;
    };
    void task.then(release, release);
    return task;
  }

  const api = createClient<paths>({
    ...defaultInit,
    async fetch(request) {
      const write = !['GET', 'HEAD', 'OPTIONS'].includes(request.method);
      const url = new URL(request.url);
      if (url.pathname.startsWith('/api/v1/auth/') &&
          url.pathname !== '/api/v1/auth/register' &&
          url.pathname !== '/api/v1/auth/csrf') {
        throw new Error('ใช้ session lifecycle สำหรับการเข้าสู่ระบบและออกจากระบบ');
      }
      if (url.pathname === '/api/v1/auth/csrf') {
        const token = await initialize();
        return Response.json(token);
      }
      if (transition) await transition;
      const started = generation;
      if (write) writes += 1;
      try {
        if (write) {
          const token = await initialize();
          if (started !== generation) throw new SessionChanged();
          request.headers.set(token.headerName, token.token);
        }
        const response = await fetcher(request);
        if (started !== generation) throw new SessionChanged();
        if (response.status === 401) {
          clear();
          onExpired();
        }
        return response;
      } finally {
        if (write) writes -= 1;
      }
    },
  });

  function authenticate<T>(work: () => Promise<T>): Promise<T> {
    if (transition || writes) return Promise.reject(new Error('รอให้รายการก่อนหน้าเสร็จสิ้น'));
    const task = Promise.resolve().then(work);
    transition = task;
    const release = () => { if (transition === task) transition = undefined; };
    void task.then(release, release);
    return task;
  }

  const headers = async () => {
    const token = await initialize();
    return { [token.headerName]: token.token };
  };

  return {
    api, clear, initialize,
    login(body: components['schemas']['LoginInput']) {
      return authenticate(async () => {
        const result = await transport.POST('/api/v1/auth/login', { body, headers: await headers() });
        if (result.response.ok) {
          clear();
          await initialize();
        }
        return result;
      });
    },
    logout() {
      return authenticate(async () => {
        const result = await transport.POST('/api/v1/auth/logout', { body: {}, headers: await headers() });
        if (result.response.ok || result.response.status === 401) {
          clear();
          onExpired();
        }
        return result;
      });
    },
  };
}
