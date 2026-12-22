import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { errorMessage, searchPatients } from '../api'
import type { PatientSearch, PatientSummary } from '../api'

const inputClass =
  'w-full rounded border border-slate-300 px-3 py-2 text-sm focus:border-teal-600 focus:outline-none'

export interface SearchPrefill {
  fromSearch: true
  q?: string
  phone?: string
  dateOfBirth?: string
}

export default function PatientsPage() {
  const { session } = useAuth()
  const token = session?.accessToken ?? ''
  const canCreate = session?.permissions.includes('PATIENT_CREATE') ?? false
  const navigate = useNavigate()

  const [mrn, setMrn] = useState('')
  const [q, setQ] = useState('')
  const [phone, setPhone] = useState('')
  const [dob, setDob] = useState('')

  const [results, setResults] = useState<PatientSummary[] | null>(null)
  const [searched, setSearched] = useState<PatientSearch>({})
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    const terms: PatientSearch = {}
    if (mrn.trim()) terms.mrn = mrn.trim()
    if (q.trim()) terms.q = q.trim()
    if (phone.trim()) terms.phone = phone.trim()
    if (dob) terms.dateOfBirth = dob
    if (Object.keys(terms).length === 0) {
      setError('Enter at least one search term.')
      return
    }
    setBusy(true)
    try {
      setResults(await searchPatients(token, terms))
      setSearched(terms)
    } catch (err) {
      setResults(null)
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  function handleRegister() {
    // Registration is only reachable from a search, so duplicates get a chance to show up first
    const state: SearchPrefill = {
      fromSearch: true,
      q: searched.q,
      phone: searched.phone,
      dateOfBirth: searched.dateOfBirth,
    }
    navigate('/patients/new', { state })
  }

  function handleClear() {
    setMrn('')
    setQ('')
    setPhone('')
    setDob('')
    setResults(null)
    setError('')
  }

  return (
    <div>
      <h2 className="mb-4 text-xl font-semibold text-slate-800">Patients</h2>

      <form onSubmit={handleSearch} className="mb-4 rounded bg-white p-4 shadow">
        <p className="mb-3 text-sm text-slate-600">
          Search before registering, so the same person is not registered twice.
        </p>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <label className="text-sm text-slate-700">
            MRN
            <input
              className={inputClass}
              placeholder="RPR000000013"
              value={mrn}
              onChange={(e) => setMrn(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            Name
            <input
              className={inputClass}
              placeholder="Name or part of it"
              value={q}
              onChange={(e) => setQ(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            Phone
            <input
              className={inputClass}
              placeholder="10-digit mobile"
              inputMode="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            Date of birth
            <input
              className={inputClass}
              type="date"
              value={dob}
              onChange={(e) => setDob(e.target.value)}
            />
          </label>
        </div>
        <div className="mt-4 flex gap-2">
          <button
            type="submit"
            disabled={busy}
            className="rounded bg-teal-700 px-4 py-2 text-sm font-medium text-white hover:bg-teal-800 disabled:opacity-60"
          >
            {busy ? 'Searching...' : 'Search'}
          </button>
          <button
            type="button"
            onClick={handleClear}
            className="rounded border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
          >
            Clear
          </button>
        </div>
      </form>

      {error && (
        <div role="alert" className="mb-4 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {results && (
        <div className="rounded bg-white shadow">
          <div className="flex items-center justify-between px-4 py-3">
            <p className="text-sm text-slate-700">
              {results.length === 0
                ? 'No patients found.'
                : results.length + (results.length === 1 ? ' patient found' : ' patients found')}
            </p>
            {canCreate && (
              <button
                onClick={handleRegister}
                className="rounded bg-teal-700 px-3 py-2 text-sm font-medium text-white hover:bg-teal-800"
              >
                {results.length === 0
                  ? 'Register new patient'
                  : 'Not the same person? Register new patient'}
              </button>
            )}
          </div>

          {results.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-slate-600">
                  <tr>
                    <th className="px-4 py-2">MRN</th>
                    <th className="px-4 py-2">Name</th>
                    <th className="px-4 py-2">Date of birth</th>
                    <th className="px-4 py-2">Gender</th>
                    <th className="px-4 py-2">Phone</th>
                    <th className="px-4 py-2">City</th>
                    <th className="px-4 py-2"></th>
                  </tr>
                </thead>
                <tbody>
                  {results.map((p) => (
                    <tr key={p.id} className="border-t border-slate-100">
                      <td className="px-4 py-2 font-mono">{p.mrn}</td>
                      <td className="px-4 py-2 font-medium">{p.fullName}</td>
                      <td className="px-4 py-2">
                        {p.dateOfBirth ?? '-'}
                        {p.dobEstimated && ' (estimated)'}
                      </td>
                      <td className="px-4 py-2">{p.gender}</td>
                      <td className="px-4 py-2">{p.primaryPhone ?? '-'}</td>
                      <td className="px-4 py-2">{p.city ?? '-'}</td>
                      <td className="px-4 py-2 text-right">
                        <Link to={'/patients/' + p.id} className="text-teal-700 hover:underline">
                          Open
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
