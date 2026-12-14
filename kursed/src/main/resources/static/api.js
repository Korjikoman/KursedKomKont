'use strict';

const KomKontApi = (() => {
  const jsonType = 'application/json';
  const refreshStorageKey = 'komkont.refresh-token';

  class ApiError extends Error {
    constructor(status, message, existingApplicantId) {
      super(message);
      this.status = status;
      this.existingApplicantId = existingApplicantId;
    }
  }

  async function send({ method = 'GET', path, body, query }, token, signal) {
    const url = new URL(path, window.location.origin);
    for (const [key, value] of Object.entries(query ?? {})) {
      if (value != null && value !== '') url.searchParams.set(key, value);
    }
    const headers = { Accept: jsonType };
    if (token) headers.Authorization = 'Bearer ' + token;
    // Маршруты документов требуют этот тип даже для удаления без тела.
    if (body !== undefined || method === 'DELETE') headers['Content-Type'] = jsonType;

    let response;
    try {
      response = await fetch(url, {
        method, headers, signal, body: body === undefined ? undefined : JSON.stringify(body),
      });
    } catch (error) {
      if (signal?.aborted) throw error;
      throw new ApiError(0, 'Не удалось связаться с сервером.');
    }
    const text = await response.text();
    const data = text && response.headers.get('content-type')?.includes(jsonType) ? JSON.parse(text) : null;
    if (!response.ok || data?.isError) {
      const message = data?.error || data?.message || (response.status === 401
        ? 'Сессия истекла. Войдите снова.' : 'Запрос не выполнен (HTTP ' + response.status + ').');
      throw new ApiError(response.status, message, data?.existingApplicantId);
    }
    return data;
  }

  async function loadAccount({ accessToken, refreshToken, abort }) {
    const account = await send({ path: '/auth/me' }, accessToken, abort.signal);
    const roles = account.roles.map(assignment => assignment.role.toLowerCase());
    const writes = Object.fromEntries(account.roles.map(assignment =>
      [assignment.role.toLowerCase(), assignment.permission === 'READ_WRITE']));
    if (!roles.length) throw new ApiError(403, 'У учётной записи нет доступных ролей.');
    return { accessToken, refreshToken, abort, login: account.login, accountId: account.accountId, roles, writes };
  }

  function rememberRefreshToken(token) {
    try {
      if (token) sessionStorage.setItem(refreshStorageKey, token);
      else sessionStorage.removeItem(refreshStorageKey);
    } catch {
      // Если хранилище вкладки недоступно, авторизация работает до перезагрузки.
    }
  }

  function savedRefreshToken() {
    try {
      return sessionStorage.getItem(refreshStorageKey);
    } catch {
      return null;
    }
  }

  async function login(credentials, abort) {
    const tokens = await send({ method: 'POST', path: '/auth/login', body: credentials }, null, abort.signal);
    const account = await loadAccount({ ...tokens, abort });
    abort.signal.throwIfAborted();
    rememberRefreshToken(account.refreshToken);
    return account;
  }

  function renew(session) {
    session.refreshing ??= send({
      method: 'POST', path: '/auth/refresh', body: { refreshToken: session.refreshToken },
    }, null, session.abort.signal).then(({ accessToken }) => {
      session.accessToken = accessToken;
    }).finally(() => { session.refreshing = null; });
    return session.refreshing;
  }

  async function restore(abort) {
    const refreshToken = savedRefreshToken();
    if (!refreshToken) return null;
    const saved = { refreshToken, abort };
    try {
      await renew(saved);
      return await loadAccount(saved);
    } catch (error) {
      if (error.status === 401 || error.status === 403) rememberRefreshToken(null);
      throw error;
    }
  }

  async function request(session, options, signal) {
    const accessToken = session.accessToken;
    try {
      return await send(options, accessToken, signal);
    } catch (error) {
      if (error.status !== 401) throw error;
      signal?.throwIfAborted();
      if (session.accessToken === accessToken) await renew(session);
      return send(options, session.accessToken, signal);
    }
  }

  return { login, restore, request, clearSession: () => rememberRefreshToken(null) };
})();
