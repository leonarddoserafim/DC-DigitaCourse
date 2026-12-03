const API_BASE = (import.meta.env.VITE_API_URL ?? '/api').replace(/\/$/, '')
const TOKEN_KEY = 'digitacourse:token:v1'
const REFRESH_KEY = 'digitacourse:refresh:v1'

// Etapa 02 guardava contas e sessão simuladas no navegador. A Etapa 03 usa a API,
// então os dados antigos são removidos para não deixar informações obsoletas.
try {
  window.localStorage.removeItem('digitacourse:accounts:v1')
  window.localStorage.removeItem('digitacourse:session:v1')
} catch {
  // Storage may be unavailable; the app still works in memory.
}

export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

function readStoredToken() {
  try {
    return window.localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

function readStoredRefreshToken() {
  try {
    return window.localStorage.getItem(REFRESH_KEY)
  } catch {
    return null
  }
}

let token = readStoredToken()
let refreshToken = readStoredRefreshToken()
let refreshPromise = null

export function getToken() {
  return token
}

export function getRefreshToken() {
  return refreshToken
}

export function storeToken(value) {
  token = value
  try {
    window.localStorage.setItem(TOKEN_KEY, value)
  } catch {
    // The session still works in memory when storage is unavailable.
  }
}

export function storeRefreshToken(value) {
  refreshToken = value
  try {
    if (value) window.localStorage.setItem(REFRESH_KEY, value)
    else window.localStorage.removeItem(REFRESH_KEY)
  } catch {
    // Ignore storage failures.
  }
}

// Guarda a sessão completa devolvida por login, cadastro, demo e refresh.
export function storeSession(session) {
  if (session?.token) storeToken(session.token)
  if (session?.refreshToken) storeRefreshToken(session.refreshToken)
}

export function clearToken() {
  token = null
  refreshToken = null
  try {
    window.localStorage.removeItem(TOKEN_KEY)
    window.localStorage.removeItem(REFRESH_KEY)
  } catch {
    // Ignore storage failures.
  }
}

async function refreshAccessToken() {
  if (!refreshToken) return false
  if (refreshPromise) return refreshPromise

  refreshPromise = fetch(`${API_BASE}/auth/refresh`, {
    method: 'POST',
    headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
    .then(async (response) => {
      const raw = await response.text()
      let payload = null
      try {
        payload = raw ? JSON.parse(raw) : null
      } catch {
        payload = null
      }
      if (!response.ok || !payload?.token) {
        clearToken()
        return false
      }
      storeSession(payload)
      return true
    })
    .catch(() => {
      clearToken()
      return false
    })
    .finally(() => {
      refreshPromise = null
    })

  return refreshPromise
}

async function request(path, { method = 'GET', body, auth = true, retry = true } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth && token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError('Não foi possível conectar à API. Verifique se o back-end está em execução.')
  }

  const raw = await response.text()
  let payload = null
  if (raw) {
    try {
      payload = JSON.parse(raw)
    } catch {
      payload = null
    }
  }

  if (!response.ok) {
    if (response.status === 401 && auth && retry) {
      const renewed = await refreshAccessToken()
      if (renewed) return request(path, { method, body, auth, retry: false })
    }
    if (response.status === 401 && auth) clearToken()
    throw new ApiError(
      payload?.message ?? `Não foi possível concluir a solicitação (${response.status}).`,
      response.status,
    )
  }

  return payload
}

export const api = {
  getCatalog: () => request('/catalog', { auth: false }),
  login: (credentials) =>
    request('/auth/login', { method: 'POST', body: credentials, auth: false }),
  demoLogin: () => request('/auth/demo', { method: 'POST', auth: false }),
  signup: (data) => request('/auth/signup', { method: 'POST', body: data, auth: false }),
  logout: (refresh) =>
    request('/auth/logout', {
      method: 'POST',
      body: refresh ? { refreshToken: refresh } : undefined,
      auth: false,
      retry: false,
    }),
  forgotPassword: (email) =>
    request('/auth/forgot-password', { method: 'POST', body: { email }, auth: false }),
  resetPassword: (tokenValue, password) =>
    request('/auth/reset-password', {
      method: 'POST',
      body: { token: tokenValue, password },
      auth: false,
    }),
  verifyEmail: (tokenValue) =>
    request('/auth/verify-email', { method: 'POST', body: { token: tokenValue }, auth: false }),
  confirmEmailChange: (tokenValue) =>
    request('/auth/confirm-email-change', {
      method: 'POST',
      body: { token: tokenValue },
      auth: false,
    }),
  resendVerification: () => request('/me/verify-email/resend', { method: 'POST' }),
  me: () => request('/me'),
  updateProfile: (data) => request('/me', { method: 'PATCH', body: data }),
  resetProgress: () => request('/me/reset-progress', { method: 'POST' }),
  restoreDemo: () => request('/me/restore-demo', { method: 'POST' }),
  sessions: () => request('/me/sessions'),
  revokeSession: (sessionId) =>
    request(`/me/sessions/${encodeURIComponent(sessionId)}`, { method: 'DELETE' }),
  revokeAllSessions: () => request('/me/sessions', { method: 'DELETE' }),
  changePassword: (currentPassword, newPassword) =>
    request('/me/password', {
      method: 'POST',
      body: { currentPassword, newPassword },
    }),
  requestEmailChange: (newEmail, password) =>
    request('/me/email', { method: 'PATCH', body: { newEmail, password } }),
  deleteAccount: (password, confirmation) =>
    request('/me', { method: 'DELETE', body: { password, confirmation } }),
  exportData: () => request('/me/export'),
  consents: () => request('/me/consents'),
  acceptConsents: () => request('/me/consents', { method: 'POST' }),
  recordAttempt: (lessonId, data) =>
    request(`/lessons/${encodeURIComponent(lessonId)}/attempts`, {
      method: 'POST',
      body: data,
    }),
  markNotificationRead: (notificationId) =>
    request(`/notifications/${encodeURIComponent(notificationId)}/read`, {
      method: 'PATCH',
    }),
  markAllNotificationsRead: () => request('/notifications/read-all', { method: 'PATCH' }),
}
