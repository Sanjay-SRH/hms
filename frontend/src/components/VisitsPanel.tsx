import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useAuth } from '../auth/AuthContext'
import {
  admitEncounter,
  changeEncounterStatus,
  encounterHistory,
  errorMessage,
  listEncounters,
  startEncounter,
} from '../api'
import type {
  Encounter,
  EncounterClass,
  EncounterStatus,
  PayerType,
  StatusHistoryEntry,
} from '../api'

const inputClass =
  'rounded border border-slate-300 px-3 py-2 text-sm focus:border-teal-600 focus:outline-none'

// Until the appointments module adds real departments, the list is fixed here
const DEPARTMENTS = [
  'General Medicine',
  'Paediatrics',
  'Orthopaedics',
  'Gynaecology',
  'ENT',
  'Emergency',
]

const PAYERS: PayerType[] = ['SELF', 'INSURANCE', 'CORPORATE', 'SCHEME']

const NEEDS_REASON: EncounterStatus[] = [
  'CANCELLED',
  'LAMA',
  'DAMA',
  'ABSCONDED',
  'EXPIRED',
  'TRANSFERRED_OUT',
]

const LABELS: Record<EncounterStatus, string> = {
  ARRIVED: 'Arrived',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
  ADMITTED: 'Admitted',
  DISCHARGE_INITIATED: 'Discharge initiated',
  DISCHARGED: 'Discharged',
  CLOSED: 'Closed',
  LAMA: 'Left against medical advice',
  DAMA: 'Discharged against medical advice',
  ABSCONDED: 'Absconded',
  EXPIRED: 'Expired',
  TRANSFERRED_OUT: 'Transferred out',
}

const ACTION_LABELS: Partial<Record<EncounterStatus, string>> = {
  IN_PROGRESS: 'Start consultation',
  COMPLETED: 'Complete visit',
  CANCELLED: 'Cancel visit',
  DISCHARGE_INITIATED: 'Initiate discharge',
  DISCHARGED: 'Discharge',
}

function badgeClass(status: EncounterStatus): string {
  if (status === 'ARRIVED') return 'bg-sky-100 text-sky-800'
  if (status === 'IN_PROGRESS' || status === 'ADMITTED') return 'bg-teal-100 text-teal-800'
  if (status === 'DISCHARGE_INITIATED') return 'bg-amber-100 text-amber-800'
  if (status === 'COMPLETED' || status === 'DISCHARGED' || status === 'CLOSED')
    return 'bg-green-100 text-green-800'
  return 'bg-slate-200 text-slate-700'
}

type Action =
  | { kind: 'status'; visit: Encounter; status: EncounterStatus }
  | { kind: 'admit'; visit: Encounter }

export default function VisitsPanel({ patientId }: { patientId: string }) {
  const { session } = useAuth()
  const token = session?.accessToken ?? ''
  const can = (p: string) => session?.permissions.includes(p) ?? false

  const [visits, setVisits] = useState<Encounter[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)

  const [newClass, setNewClass] = useState<EncounterClass>('OP')
  const [newDept, setNewDept] = useState(DEPARTMENTS[0])
  const [newPayer, setNewPayer] = useState<PayerType>('SELF')
  const [busy, setBusy] = useState(false)

  const [action, setAction] = useState<Action | null>(null)
  const [reason, setReason] = useState('')
  const [admitDept, setAdmitDept] = useState(DEPARTMENTS[0])

  const [historyFor, setHistoryFor] = useState<string | null>(null)
  const [history, setHistory] = useState<StatusHistoryEntry[]>([])

  useEffect(() => {
    if (!token) return
    let cancelled = false
    listEncounters(token, patientId)
      .then((v) => {
        if (!cancelled) setVisits(v)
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
  }, [token, patientId, reload])

  if (!can('ENCOUNTER_READ')) return null

  const visitNumberOf = (id: string | null) =>
    visits.find((v) => v.id === id)?.visitNumber ?? null

  async function handleStart(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      await startEncounter(token, patientId, {
        encounterClass: newClass,
        department: newDept,
        payerType: newPayer,
      })
      setReload((n) => n + 1)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  function openAction(a: Action) {
    setAction(a)
    setReason('')
    setError('')
  }

  async function handleConfirm(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!action) return
    setError('')
    setBusy(true)
    try {
      if (action.kind === 'status') {
        await changeEncounterStatus(token, action.visit.id, action.status, reason.trim() || undefined)
      } else {
        await admitEncounter(token, action.visit.id, {
          department: admitDept,
          reason: reason.trim() || undefined,
        })
      }
      setAction(null)
      setHistoryFor(null)
      setReload((n) => n + 1)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  async function toggleHistory(id: string) {
    if (historyFor === id) {
      setHistoryFor(null)
      return
    }
    try {
      setHistory(await encounterHistory(token, id))
      setHistoryFor(id)
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const reasonRequired = action?.kind === 'status' && NEEDS_REASON.includes(action.status)

  return (
    <div className="mt-6 rounded bg-white p-6 shadow">
      <h3 className="mb-3 text-lg font-semibold text-slate-800">Visits</h3>

      {error && (
        <div role="alert" className="mb-3 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {can('ENCOUNTER_CREATE') && (
        <form onSubmit={handleStart} className="mb-4 flex flex-wrap items-end gap-3">
          <label className="text-sm text-slate-700">
            Type
            <select
              className={inputClass + ' mt-1 block'}
              value={newClass}
              onChange={(e) => {
                const c = e.target.value as EncounterClass
                setNewClass(c)
                if (c === 'ER') setNewDept('Emergency')
              }}
            >
              <option value="OP">Outpatient (OP)</option>
              <option value="ER">Emergency (ER)</option>
            </select>
          </label>
          <label className="text-sm text-slate-700">
            Department
            <select
              className={inputClass + ' mt-1 block'}
              value={newDept}
              onChange={(e) => setNewDept(e.target.value)}
            >
              {DEPARTMENTS.map((d) => (
                <option key={d}>{d}</option>
              ))}
            </select>
          </label>
          <label className="text-sm text-slate-700">
            Payer
            <select
              className={inputClass + ' mt-1 block'}
              value={newPayer}
              onChange={(e) => setNewPayer(e.target.value as PayerType)}
            >
              {PAYERS.map((p) => (
                <option key={p}>{p}</option>
              ))}
            </select>
          </label>
          <button
            type="submit"
            disabled={busy}
            className="rounded bg-teal-700 px-4 py-2 text-sm font-medium text-white hover:bg-teal-800 disabled:opacity-60"
          >
            Start visit
          </button>
        </form>
      )}

      {action && (
        <form
          onSubmit={handleConfirm}
          className="mb-4 rounded border border-slate-300 bg-slate-50 p-4"
        >
          <p className="text-sm font-medium text-slate-800">
            {action.kind === 'admit'
              ? 'Admit ' + action.visit.visitNumber + ' as an inpatient'
              : (ACTION_LABELS[action.status] ?? LABELS[action.status]) +
                ' (' +
                action.visit.visitNumber +
                ')'}
          </p>
          {action.kind === 'admit' && (
            <label className="mt-2 block text-sm text-slate-700">
              Ward or department
              <select
                className={inputClass + ' mt-1 block'}
                value={admitDept}
                onChange={(e) => setAdmitDept(e.target.value)}
              >
                {DEPARTMENTS.map((d) => (
                  <option key={d}>{d}</option>
                ))}
              </select>
            </label>
          )}
          <label className="mt-2 block text-sm text-slate-700">
            Reason {reasonRequired ? '(required)' : '(optional)'}
            <input
              className={inputClass + ' mt-1 w-full'}
              maxLength={500}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </label>
          <div className="mt-3 flex gap-2">
            <button
              type="submit"
              disabled={busy || (reasonRequired && reason.trim() === '')}
              className="rounded bg-teal-700 px-4 py-2 text-sm font-medium text-white hover:bg-teal-800 disabled:opacity-60"
            >
              Confirm
            </button>
            <button
              type="button"
              onClick={() => setAction(null)}
              className="rounded border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-white"
            >
              Cancel
            </button>
          </div>
        </form>
      )}

      {loading ? (
        <p className="text-sm text-slate-600">Loading...</p>
      ) : visits.length === 0 ? (
        <p className="text-sm text-slate-600">No visits yet.</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-slate-600">
              <tr>
                <th className="px-3 py-2">Visit</th>
                <th className="px-3 py-2">Type</th>
                <th className="px-3 py-2">Department</th>
                <th className="px-3 py-2">Status</th>
                <th className="px-3 py-2">Started</th>
                <th className="px-3 py-2">Ended</th>
                <th className="px-3 py-2"></th>
              </tr>
            </thead>
            <tbody>
              {visits.map((v) => {
                const mayChange =
                  v.encounterClass === 'IP' ? can('ENCOUNTER_ADMIT') : can('ENCOUNTER_UPDATE')
                return (
                  <tr key={v.id} className="border-t border-slate-100 align-top">
                    <td className="px-3 py-2 font-mono">
                      {v.visitNumber}
                      {visitNumberOf(v.parentEncounterId) && (
                        <div className="font-sans text-xs text-slate-500">
                          from {visitNumberOf(v.parentEncounterId)}
                        </div>
                      )}
                    </td>
                    <td className="px-3 py-2">{v.encounterClass}</td>
                    <td className="px-3 py-2">{v.department}</td>
                    <td className="px-3 py-2">
                      <span
                        className={
                          'rounded px-2 py-0.5 text-xs font-medium ' + badgeClass(v.status)
                        }
                      >
                        {LABELS[v.status]}
                      </span>
                    </td>
                    <td className="px-3 py-2">{new Date(v.startDatetime).toLocaleString()}</td>
                    <td className="px-3 py-2">
                      {v.endDatetime ? new Date(v.endDatetime).toLocaleString() : '-'}
                    </td>
                    <td className="space-x-3 px-3 py-2 text-right">
                      {mayChange &&
                        v.nextStatuses.map((s) => (
                          <button
                            key={s}
                            onClick={() => openAction({ kind: 'status', visit: v, status: s })}
                            className="text-teal-700 hover:underline"
                          >
                            {ACTION_LABELS[s] ?? LABELS[s]}
                          </button>
                        ))}
                      {v.canAdmit && can('ENCOUNTER_ADMIT') && (
                        <button
                          onClick={() => openAction({ kind: 'admit', visit: v })}
                          className="text-teal-700 hover:underline"
                        >
                          Admit
                        </button>
                      )}
                      <button
                        onClick={() => toggleHistory(v.id)}
                        className="text-slate-600 hover:underline"
                      >
                        {historyFor === v.id ? 'Hide history' : 'History'}
                      </button>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}

      {historyFor && (
        <div className="mt-4 rounded border border-slate-200 p-3">
          <p className="mb-2 text-sm font-medium text-slate-700">
            Status history of {visitNumberOf(historyFor)}
          </p>
          <ul className="space-y-1 text-sm text-slate-700">
            {history.map((h, i) => (
              <li key={i}>
                {new Date(h.changedAt).toLocaleString()}: {h.fromStatus ? LABELS[h.fromStatus] : 'Start'}{' '}
                &rarr; {LABELS[h.toStatus]}
                {h.changedBy ? ' by ' + h.changedBy : ''}
                {h.reason ? ' (' + h.reason + ')' : ''}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
