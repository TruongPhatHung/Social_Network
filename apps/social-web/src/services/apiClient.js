import { useAuthStore } from '../stores/authStore';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export class ApiClientError extends Error {
  constructor(err) {
    super(err.message || 'Đã xảy ra lỗi khi kết nối máy chủ');
    this.status = err.status;
    this.code = err.code;
    this.details = err.details;
  }
}

function safeParseJson(text) {
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

async function tryRefreshToken() {
  const { refreshToken, setSession, clearSession } = useAuthStore.getState();
  if (!refreshToken) {
    clearSession();
    return null;
  }
  try {
    const res = await fetch(API_BASE_URL + '/api/v1/auth/refresh', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken })
    });
    if (!res.ok) {
      clearSession();
      return null;
    }
    const data = await res.json();
    setSession(data);
    return data.accessToken;
  } catch {
    clearSession();
    return null;
  }
}

export async function apiRequest(path, options = {}, retryAfterRefresh = true) {
  const { auth = true, headers, ...rest } = options;
  const reqHeaders = new Headers(headers);
  const isFormData = typeof FormData !== 'undefined' && rest.body instanceof FormData;

  if (!reqHeaders.has('Content-Type') && rest.body && !isFormData) {
    reqHeaders.set('Content-Type', 'application/json');
  }

  if (auth) {
    const token = useAuthStore.getState().accessToken;
    if (token) {
      reqHeaders.set('Authorization', 'Bearer ' + token);
    }
  }

  const response = await fetch(API_BASE_URL + path, {
    ...rest,
    headers: reqHeaders
  });

  if (response.status === 401 && auth && retryAfterRefresh) {
    const newToken = await tryRefreshToken();
    if (newToken) {
      return apiRequest(path, options, false);
    }
  }

  if (response.status === 204) {
    return undefined;
  }

  const text = await response.text();
  const payload = safeParseJson(text);

  if (!response.ok) {
    throw new ApiClientError(
      payload && typeof payload === 'object'
        ? {
            status: response.status,
            ...payload,
            message: payload.message || response.statusText || 'Yêu cầu thất bại'
          }
        : { status: response.status, message: response.statusText || 'Yêu cầu thất bại' }
    );
  }

  return payload;
}
