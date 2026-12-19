import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useAuth } from '../auth/AuthContext'
import {
  createUser,
  errorMessage,
  listRoles,
  listUsers,
  setUserActive,
} from '../api'
import type { UserSummary } from '../api'

const inputClass =
  'w-full rounded border border-slate-300 px-3 py-2 text-sm focus:border-teal-600 focus:outline-none'

export default function UsersPage() {
  const { session } = useAuth()
  const token = session?.accessToken ?? ''

  const [users, setUsers] = useState<UserSummary[]>([])
  const [roles, setRoles] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [busy, setBusy] = useState(false)
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [fullName, setFullName] = useState('')
  const [password, setPassword] = useState('')
  const [selected, setSelected] = useState<string[]>([])

  useEffect(() => {
    if (!token) return
    let cancelled = false
    Promise.all([listUsers(token), listRoles(token)])
      .then(([u, r]) => {
        if (cancelled) return
        setUsers(u)
        setRoles(r)
      })
      .catch((e: unknown) => {
        if (!cancelled) setError(errorMessage(e))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [token])

  async function refresh() {
    try {
      setUsers(await listUsers(token))
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  function toggleRole(role: string) {
    setSelected((prev) =>
      prev.includes(role) ? prev.filter((r) => r !== role) : [...prev, role],
    )
  }

  async function handleCreate(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    if (selected.length === 0) {
      setError('Choose at least one role.')
      return
    }
    setBusy(true)
    try {
      await createUser(token, {
        username: username.trim(),
        email: email.trim(),
        fullName: fullName.trim(),
        password,
        roles: selected,
      })
      setUsername('')
      setEmail('')
      setFullName('')
      setPassword('')
      setSelected([])
      setShowForm(false)
      await refresh()
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  async function toggleActive(u: UserSummary) {
    setError('')
    try {
      await setUserActive(token, u.id, !u.active)
      await refresh()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold text-slate-800">Users</h2>
        <button
          onClick={() => setShowForm((s) => !s)}
          className="rounded bg-teal-700 px-3 py-2 text-sm font-medium text-white hover:bg-teal-800"
        >
          {showForm ? 'Cancel' : 'Add user'}
        </button>
      </div>

      {error && (
        <div role="alert" className="mb-4 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {showForm && (
        <form onSubmit={handleCreate} className="mb-6 rounded bg-white p-4 shadow">
          <div className="grid gap-3 sm:grid-cols-2">
            <input
              className={inputClass}
              placeholder="Username (3+ characters)"
              required
              minLength={3}
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
            <input
              className={inputClass}
              placeholder="Full name"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
            />
            <input
              className={inputClass}
              type="email"
              placeholder="Email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
            <input
              className={inputClass}
              type="password"
              placeholder="Password (8+ characters)"
              required
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <p className="mb-1 mt-4 text-sm font-medium text-slate-700">Roles</p>
          <div className="flex flex-wrap gap-4">
            {roles.map((role) => (
              <label key={role} className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={selected.includes(role)}
                  onChange={() => toggleRole(role)}
                />
                {role}
              </label>
            ))}
          </div>

          <button
            type="submit"
            disabled={busy}
            className="mt-4 rounded bg-teal-700 px-4 py-2 text-sm font-medium text-white hover:bg-teal-800 disabled:opacity-60"
          >
            {busy ? 'Creating...' : 'Create user'}
          </button>
        </form>
      )}

      {loading ? (
        <p className="text-slate-600">Loading...</p>
      ) : (
        <div className="overflow-x-auto rounded bg-white shadow">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-slate-600">
              <tr>
                <th className="px-4 py-2">Username</th>
                <th className="px-4 py-2">Name</th>
                <th className="px-4 py-2">Email</th>
                <th className="px-4 py-2">Roles</th>
                <th className="px-4 py-2">Last login</th>
                <th className="px-4 py-2">Status</th>
                <th className="px-4 py-2"></th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id} className="border-t border-slate-100">
                  <td className="px-4 py-2 font-medium">{u.username}</td>
                  <td className="px-4 py-2">{u.fullName}</td>
                  <td className="px-4 py-2">{u.email}</td>
                  <td className="px-4 py-2">{u.roles.join(', ')}</td>
                  <td className="px-4 py-2">
                    {u.lastLoginAt ? new Date(u.lastLoginAt).toLocaleString() : '-'}
                  </td>
                  <td className="px-4 py-2">
                    <span
                      className={
                        'rounded px-2 py-0.5 text-xs font-medium ' +
                        (u.active
                          ? 'bg-green-100 text-green-800'
                          : 'bg-slate-200 text-slate-600')
                      }
                    >
                      {u.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="px-4 py-2 text-right">
                    <button
                      onClick={() => toggleActive(u)}
                      className="text-sm text-teal-700 hover:underline"
                    >
                      {u.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
