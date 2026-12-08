const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function request(path, { token, responseType = 'json', ...options } = {}) {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })

  const data = response.status === 204
    ? null
    : responseType === 'text'
      ? await response.text()
      : await response.json().catch(() => null)

  if (response.status === 401 && typeof window !== 'undefined') {
    window.dispatchEvent(new Event('bankease:unauthorized'))
  }
  if (!response.ok) {
    const message = typeof data === 'string' ? data : data?.message || `Request failed (${response.status}).`
    const fields = typeof data === 'object' && data?.fields ? Object.values(data.fields).join(' ') : ''
    throw new ApiError(fields ? `${message} ${fields}` : message, response.status)
  }
  return data
}

export function apiRequest(path, options) {
  return request(path, options)
}

export function apiRequestText(path, options) {
  return request(path, { ...options, responseType: 'text' })
}

export function createIdempotencyKey() {
  return globalThis.crypto?.randomUUID?.() || `bankease-${Date.now()}-${Math.random().toString(36).slice(2)}`
}