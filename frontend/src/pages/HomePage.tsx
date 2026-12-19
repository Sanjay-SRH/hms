import { useAuth } from '../auth/AuthContext'

export default function HomePage() {
  const { session } = useAuth()

  if (!session) return null

  return (
    <div>
      <h2 className="mb-2 text-xl font-semibold text-slate-800">
        Welcome, {session.username}
      </h2>
      <p className="mb-4 text-slate-600">You are signed in. Your permissions:</p>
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
    </div>
  )
}
