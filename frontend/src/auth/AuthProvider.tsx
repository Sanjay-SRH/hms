import { useState } from 'react'
import type { ReactNode } from 'react'
import { loginRequest } from '../api'
import type { LoginResponse } from '../api'
import { AuthContext } from './AuthContext'

const STORAGE_KEY = 'hms.session'

function loadSession(): LoginResponse | null {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as LoginResponse) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<LoginResponse | null>(loadSession)

  async function login(username: string, password: string) {
    const result = await loginRequest(username, password)
    try {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(result))
    } catch {
      // storage can be blocked; the session then lasts until page reload
    }
    setSession(result)
  }

  function logout() {
    try {
      sessionStorage.removeItem(STORAGE_KEY)
    } catch {
      // ignore
    }
    setSession(null)
  }

  return (
    <AuthContext.Provider value={{ session, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}
