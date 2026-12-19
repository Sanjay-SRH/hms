import { useEffect, useState } from 'react'
import { useAuth } from '../auth/AuthContext'
import { errorMessage, listAudit } from '../api'
import type { AuditEvent } from '../api'

export default function AuditPage() {
  const { session } = useAuth()
  const token = session?.accessToken ?? ''

  const [events, setEvents] = useState<AuditEvent[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) return
    let cancelled = false
    listAudit(token, 100)
      .then((data) => {
        if (!cancelled) setEvents(data)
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

  async function reload() {
    setError('')
    try {
      setEvents(await listAudit(token, 100))
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold text-slate-800">Audit log</h2>
        <button
          onClick={reload}
          className="rounded bg-teal-700 px-3 py-2 text-sm font-medium text-white hover:bg-teal-800"
        >
          Refresh
        </button>
      </div>

      {error && (
        <div role="alert" className="mb-4 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {loading ? (
        <p className="text-slate-600">Loading...</p>
      ) : (
        <div className="overflow-x-auto rounded bg-white shadow">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-slate-600">
              <tr>
                <th className="px-4 py-2">Time</th>
                <th className="px-4 py-2">User</th>
                <th className="px-4 py-2">Method</th>
                <th className="px-4 py-2">Path</th>
                <th className="px-4 py-2">Status</th>
                <th className="px-4 py-2">IP</th>
              </tr>
            </thead>
            <tbody>
              {events.map((ev) => (
                <tr key={ev.id} className="border-t border-slate-100">
                  <td className="whitespace-nowrap px-4 py-2">
                    {new Date(ev.timestamp).toLocaleString()}
                  </td>
                  <td className="px-4 py-2">{ev.username}</td>
                  <td className="px-4 py-2">{ev.method}</td>
                  <td className="px-4 py-2">{ev.path}</td>
                  <td
                    className={
                      'px-4 py-2 font-medium ' +
                      (ev.status >= 400 ? 'text-red-600' : 'text-green-700')
                    }
                  >
                    {ev.status}
                  </td>
                  <td className="px-4 py-2">{ev.ip}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
