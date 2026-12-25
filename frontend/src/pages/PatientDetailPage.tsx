import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { errorMessage, getPatient } from '../api'
import type { PatientDetail } from '../api'
import VisitsPanel from '../components/VisitsPanel'

function Field({ label, value }: { label: string; value: string | null | undefined }) {
  return (
    <div>
      <dt className="text-xs uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="text-sm text-slate-800">{value ? value : '-'}</dd>
    </div>
  )
}

export default function PatientDetailPage() {
  const { id } = useParams()
  const { session } = useAuth()
  const token = session?.accessToken ?? ''

  const [patient, setPatient] = useState<PatientDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token || !id) return
    let cancelled = false
    getPatient(token, id)
      .then((p) => {
        if (!cancelled) setPatient(p)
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
  }, [token, id])

  return (
    <div>
      <Link to="/patients" className="text-sm text-teal-700 hover:underline">
        &larr; Back to search
      </Link>

      {loading && <p className="mt-4 text-slate-600">Loading...</p>}

      {error && (
        <div role="alert" className="mt-4 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {patient && (
        <div className="mt-4 rounded bg-white p-6 shadow">
          <div className="flex flex-wrap items-center gap-3">
            <h2 className="text-xl font-semibold text-slate-800">{patient.fullName}</h2>
            <span className="rounded bg-teal-100 px-2 py-0.5 font-mono text-sm text-teal-800">
              {patient.mrn}
            </span>
            {patient.identityStatus === 'PROVISIONAL' && (
              <span className="rounded bg-amber-100 px-2 py-0.5 text-xs font-medium text-amber-800">
                Provisional identity
              </span>
            )}
            {!patient.active && (
              <span className="rounded bg-slate-200 px-2 py-0.5 text-xs font-medium text-slate-600">
                Inactive
              </span>
            )}
          </div>

          <dl className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Field
              label="Date of birth"
              value={
                patient.dateOfBirth
                  ? patient.dateOfBirth + (patient.dobEstimated ? ' (estimated from age)' : '')
                  : null
              }
            />
            <Field label="Gender" value={patient.gender} />
            <Field label="Blood group" value={patient.bloodGroup} />
            <Field
              label="Phone"
              value={patient.primaryPhone ?? (patient.phoneDeclined ? 'Declined to give' : null)}
            />
            <Field label="Email" value={patient.email} />
            <Field label="Address" value={patient.addressLine} />
            <Field label="City" value={patient.city} />
            <Field label="State" value={patient.state} />
            <Field label="Pin code" value={patient.pinCode} />
            <Field
              label="Registered on"
              value={new Date(patient.registrationDatetime).toLocaleString()}
            />
          </dl>
        </div>
      )}

      {patient && id && <VisitsPanel patientId={id} />}
    </div>
  )
}
