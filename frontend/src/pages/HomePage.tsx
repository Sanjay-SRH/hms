import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export default function HomePage() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()

  if (!session) return null

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="min-h-screen bg-slate-100">
      <header className="flex items-center justify-between bg-teal-700 px-6 py-3 text-white">
        <span className="text-lg font-semibold">Hospital Management System</span>
        <div className="flex items-center gap-4 text-sm">
          <span>
            {session.username} ({session.roles.join(', ')})
          </span>
          <button
            onClick={handleLogout}
            className="rounded bg-white/20 px-3 py-1 hover:bg-white/30"
          >
            Sign out
          </button>
        </div>
      </header>

      <main className="mx-auto max-w-3xl p-6">
        <h2 className="mb-2 text-xl font-semibold text-slate-800">
          Welcome, {session.username}
        </h2>
        <p className="mb-4 text-slate-600">
          You are signed in. Your permissions:
        </p>
        <div className="flex flex-wrap gap-2">
          {session.permissions.map((p) => (
            <span
              key={p}
              className="rounded bg-teal-100 px-2 py-1 text-xs font-medium text-teal-800"
            >
              {p}
            </span>
          ))}
        </div>
      </main>
    </div>
  )
}