export interface LoginResponse {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
  username: string
  roles: string[]
  permissions: string[]
}

export interface UserSummary {
  id: string
  username: string
  email: string
  fullName: string
  active: boolean
  roles: string[]
  lastLoginAt: string | null
  createdAt: string
}

export interface NewUser {
  username: string
  email: string
  fullName: string
  password: string
  roles: string[]
}

export interface AuditEvent {
  id: string
  timestamp: string
  username: string
  method: string
  path: string
  status: number
  ip: string
}

export class ApiError extends Error {
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export function errorMessage(e: unknown): string {
  return e instanceof Error ? e.message : 'Something went wrong'
}

function friendlyMessage(status: number): string {
  switch (status) {
    case 400:
      return 'Please check the details (valid email, password of 8+ characters, at least one role).'
    case 401:
      return 'Your session has expired. Please sign out and sign in again.'
    case 403:
      return 'You do not have permission to do that.'
    case 404:
      return 'Not found.'
    case 409:
      return 'That username or email already exists.'
    default:
      return 'Request failed (error ' + status + ')'
  }
}

async function request<T>(
  token: string,
  path: string,
  init: RequestInit = {},
): Promise<T> {
  const res = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      Authorization: 'Bearer ' + token,
    },
  })
  if (!res.ok) throw new ApiError(res.status, friendlyMessage(res.status))
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

export async function loginRequest(
  username: string,
  password: string,
): Promise<LoginResponse> {
  const res = await fetch('/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  })
  if (res.status === 401) throw new Error('Invalid username or password')
  if (res.status === 423) throw new Error('Account is locked. Try again later.')
  if (!res.ok) throw new Error('Login failed (error ' + res.status + ')')
  return (await res.json()) as LoginResponse
}

export function listUsers(token: string): Promise<UserSummary[]> {
  return request<UserSummary[]>(token, '/api/v1/users')
}

export function listRoles(token: string): Promise<string[]> {
  return request<string[]>(token, '/api/v1/users/roles')
}

export function createUser(token: string, body: NewUser): Promise<UserSummary> {
  return request<UserSummary>(token, '/api/v1/users', {
    method: 'POST',
    body: JSON.stringify(body),
  })
}

export function setUserActive(
  token: string,
  id: string,
  active: boolean,
): Promise<UserSummary> {
  const action = active ? 'activate' : 'deactivate'
  return request<UserSummary>(token, '/api/v1/users/' + id + '/' + action, {
    method: 'POST',
  })
}

export function listAudit(token: string, size = 50): Promise<AuditEvent[]> {
  return request<AuditEvent[]>(token, '/api/v1/audit?size=' + size)
}
