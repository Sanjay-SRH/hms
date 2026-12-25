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
  body: unknown

  constructor(status: number, message: string, body: unknown = null) {
    super(message)
    this.status = status
    this.body = body
  }
}

export function errorMessage(e: unknown): string {
  return e instanceof Error ? e.message : 'Something went wrong'
}

function friendlyMessage(status: number): string {
  switch (status) {
    case 400:
      return 'Please check the details you entered.'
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
      ...(init.headers as Record<string, string> | undefined),
    },
  })
  if (!res.ok) {
    const body: unknown = await res.json().catch(() => null)
    const text =
      body && typeof body === 'object' && 'message' in body
        ? (body as { message: unknown }).message
        : null
    throw new ApiError(
      res.status,
      typeof text === 'string' && text !== '' ? text : friendlyMessage(res.status),
      body,
    )
  }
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

// ---------- Patients ----------

export type Gender = 'MALE' | 'FEMALE' | 'OTHER' | 'UNKNOWN'

export interface PatientSummary {
  id: string
  mrn: string
  fullName: string
  dateOfBirth: string | null
  dobEstimated: boolean
  gender: Gender
  primaryPhone: string | null
  city: string | null
  pinCode: string | null
}

export interface PatientDetail {
  id: string
  mrn: string
  givenName: string
  familyName: string | null
  fullName: string
  dateOfBirth: string | null
  dobEstimated: boolean
  gender: Gender
  bloodGroup: string | null
  primaryPhone: string | null
  phoneDeclined: boolean
  email: string | null
  addressLine: string | null
  city: string | null
  state: string | null
  pinCode: string | null
  identityStatus: string
  registrationDatetime: string
  active: boolean
}

export interface PatientSearch {
  mrn?: string
  q?: string
  phone?: string
  dateOfBirth?: string
}

export interface NewPatient {
  givenName: string
  familyName?: string
  dateOfBirth?: string
  ageYears?: number
  gender: Gender
  bloodGroup?: string
  phone?: string
  phoneDeclined?: boolean
  email?: string
  addressLine?: string
  city?: string
  state?: string
  pinCode?: string
  confirmedNotDuplicate?: boolean
  duplicateOverrideReason?: string
}

export interface DuplicateMatch {
  score: number
  reasons: string[]
  patient: PatientSummary
}

export interface DuplicateInfo {
  code: 'DUPLICATE_BLOCK' | 'DUPLICATE_WARN'
  message: string
  matches: DuplicateMatch[]
}

/** The duplicate-match details if this error is a 409 from patient registration. */
export function duplicateInfo(e: unknown): DuplicateInfo | null {
  if (!(e instanceof ApiError) || e.status !== 409) return null
  const b = e.body as Partial<DuplicateInfo> | null
  if (!b || typeof b.code !== 'string' || !b.code.startsWith('DUPLICATE')) return null
  return b as DuplicateInfo
}

export function searchPatients(
  token: string,
  body: PatientSearch,
): Promise<PatientSummary[]> {
  return request<PatientSummary[]>(token, '/api/v1/patients/search', {
    method: 'POST',
    body: JSON.stringify(body),
  })
}

export function getPatient(token: string, id: string): Promise<PatientDetail> {
  return request<PatientDetail>(token, '/api/v1/patients/' + id)
}

export function createPatient(
  token: string,
  body: NewPatient,
  idempotencyKey: string,
): Promise<PatientDetail> {
  return request<PatientDetail>(token, '/api/v1/patients', {
    method: 'POST',
    body: JSON.stringify(body),
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

// ---------- Visits (encounters) ----------

export type EncounterClass = 'OP' | 'IP' | 'ER' | 'DAYCARE' | 'TELE'
export type PayerType = 'SELF' | 'INSURANCE' | 'CORPORATE' | 'SCHEME'
export type EncounterStatus =
  | 'ARRIVED'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'ADMITTED'
  | 'DISCHARGE_INITIATED'
  | 'DISCHARGED'
  | 'CLOSED'
  | 'LAMA'
  | 'DAMA'
  | 'ABSCONDED'
  | 'EXPIRED'
  | 'TRANSFERRED_OUT'

export interface Encounter {
  id: string
  patientId: string
  visitNumber: string
  encounterClass: EncounterClass
  status: EncounterStatus
  department: string
  payerType: PayerType
  startDatetime: string
  endDatetime: string | null
  parentEncounterId: string | null
  nextStatuses: EncounterStatus[]
  canAdmit: boolean
}

export interface StatusHistoryEntry {
  fromStatus: EncounterStatus | null
  toStatus: EncounterStatus
  changedBy: string | null
  changedAt: string
  reason: string | null
}

export function listEncounters(token: string, patientId: string): Promise<Encounter[]> {
  return request<Encounter[]>(token, '/api/v1/patients/' + patientId + '/encounters')
}

export function startEncounter(
  token: string,
  patientId: string,
  body: { encounterClass: EncounterClass; department: string; payerType: PayerType },
): Promise<Encounter> {
  return request<Encounter>(token, '/api/v1/patients/' + patientId + '/encounters', {
    method: 'POST',
    body: JSON.stringify(body),
  })
}

export function changeEncounterStatus(
  token: string,
  id: string,
  status: EncounterStatus,
  reason?: string,
): Promise<Encounter> {
  return request<Encounter>(token, '/api/v1/encounters/' + id + '/status', {
    method: 'POST',
    body: JSON.stringify({ status, reason }),
  })
}

export function admitEncounter(
  token: string,
  id: string,
  body: { department: string; payerType?: PayerType; reason?: string },
): Promise<Encounter> {
  return request<Encounter>(token, '/api/v1/encounters/' + id + '/admit', {
    method: 'POST',
    body: JSON.stringify(body),
  })
}

export function encounterHistory(token: string, id: string): Promise<StatusHistoryEntry[]> {
  return request<StatusHistoryEntry[]>(token, '/api/v1/encounters/' + id + '/history')
}
