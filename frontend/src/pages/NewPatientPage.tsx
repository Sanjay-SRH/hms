import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { createPatient, duplicateInfo, errorMessage } from '../api'
import type { DuplicateInfo, Gender, NewPatient } from '../api'
import type { SearchPrefill } from './PatientsPage'

const inputClass =
  'w-full rounded border border-slate-300 px-3 py-2 text-sm focus:border-teal-600 focus:outline-none'

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-']

function splitName(q: string | undefined): [string, string] {
  const parts = (q ?? '').trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return ['', '']
  return [parts[0], parts.slice(1).join(' ')]
}

export default function NewPatientPage() {
  const { session } = useAuth()
  const token = session?.accessToken ?? ''
  const navigate = useNavigate()
  const location = useLocation()
  const prefill = location.state as SearchPrefill | null

  const [first, rest] = splitName(prefill?.q)

  const [givenName, setGivenName] = useState(first)
  const [familyName, setFamilyName] = useState(rest)
  const [dobMode, setDobMode] = useState<'dob' | 'age'>('dob')
  const [dob, setDob] = useState(prefill?.dateOfBirth ?? '')
  const [age, setAge] = useState('')
  const [gender, setGender] = useState<Gender | ''>('')
  const [bloodGroup, setBloodGroup] = useState('')
  const [phone, setPhone] = useState(prefill?.phone ?? '')
  const [phoneDeclined, setPhoneDeclined] = useState(false)
  const [email, setEmail] = useState('')
  const [addressLine, setAddressLine] = useState('')
  const [city, setCity] = useState('')
  const [stateName, setStateName] = useState('')
  const [pinCode, setPinCode] = useState('')

  const [dup, setDup] = useState<DuplicateInfo | null>(null)
  const [confirmed, setConfirmed] = useState(false)
  const [overrideReason, setOverrideReason] = useState('')

  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  // One key per form: a double click or a retry returns the same patient instead of a second one
  const [idemKey] = useState(() => crypto.randomUUID())

  // Registration is only reachable from a search
  if (!prefill?.fromSearch) return <Navigate to="/patients" replace />

  const blocked = dup?.code === 'DUPLICATE_BLOCK'
  const warned = dup?.code === 'DUPLICATE_WARN'
  const canSubmit =
    !busy &&
    (!blocked || overrideReason.trim().length >= 10) &&
    (!warned || confirmed)

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    if (!gender) {
      setError('Choose a gender.')
      return
    }
    if (dobMode === 'dob' && !dob) {
      setError('Enter the date of birth, or switch to "Only age known".')
      return
    }
    if (dobMode === 'age' && age === '') {
      setError('Enter the age in years.')
      return
    }

    // Empty optional fields are left out, because the server rejects empty text for formatted fields
    const body: NewPatient = { givenName: givenName.trim(), gender }
    if (familyName.trim()) body.familyName = familyName.trim()
    if (dobMode === 'dob') body.dateOfBirth = dob
    else body.ageYears = Number(age)
    if (bloodGroup) body.bloodGroup = bloodGroup
    if (phone.trim()) body.phone = phone.trim()
    else if (phoneDeclined) body.phoneDeclined = true
    if (email.trim()) body.email = email.trim()
    if (addressLine.trim()) body.addressLine = addressLine.trim()
    if (city.trim()) body.city = city.trim()
    if (stateName.trim()) body.state = stateName.trim()
    if (pinCode.trim()) body.pinCode = pinCode.trim()
    if (warned && confirmed) body.confirmedNotDuplicate = true
    if (blocked && overrideReason.trim()) body.duplicateOverrideReason = overrideReason.trim()

    setBusy(true)
    try {
      const created = await createPatient(token, body, idemKey)
      navigate('/patients/' + created.id, { replace: true })
    } catch (err) {
      const info = duplicateInfo(err)
      if (info) {
        setDup(info)
        setConfirmed(false)
      } else {
        setError(errorMessage(err))
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="max-w-4xl">
      <Link to="/patients" className="text-sm text-teal-700 hover:underline">
        &larr; Back to search
      </Link>
      <h2 className="mb-4 mt-2 text-xl font-semibold text-slate-800">Register new patient</h2>

      {error && (
        <div role="alert" className="mb-4 rounded bg-red-50 px-3 py-2 text-sm text-red-700">
          {error}
        </div>
      )}

      {dup && (
        <div
          role="alert"
          className={
            'mb-4 rounded border p-4 ' +
            (blocked ? 'border-red-300 bg-red-50' : 'border-amber-300 bg-amber-50')
          }
        >
          <p className={'text-sm font-semibold ' + (blocked ? 'text-red-800' : 'text-amber-800')}>
            {blocked ? 'Possible duplicate: registration stopped' : 'Similar patient found'}
          </p>
          <p className="mt-1 text-sm text-slate-700">{dup.message}</p>

          <ul className="mt-3 space-y-2">
            {dup.matches.map((m) => (
              <li key={m.patient.id} className="rounded bg-white p-3 text-sm shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span>
                    <span className="font-medium">{m.patient.fullName}</span>{' '}
                    <span className="font-mono text-slate-600">{m.patient.mrn}</span>
                  </span>
                  <span className="rounded bg-slate-100 px-2 py-0.5 text-xs text-slate-700">
                    Match score {m.score}
                  </span>
                </div>
                <p className="text-slate-600">
                  {m.patient.dateOfBirth ?? '-'} · {m.patient.gender} · {m.patient.primaryPhone ?? '-'}
                  {m.patient.city ? ' · ' + m.patient.city : ''}
                </p>
                <p className="text-xs text-slate-500">Why: {m.reasons.join(', ')}</p>
                <Link
                  to={'/patients/' + m.patient.id}
                  target="_blank"
                  className="text-xs text-teal-700 hover:underline"
                >
                  Open this record in a new tab
                </Link>
              </li>
            ))}
          </ul>

          {warned && (
            <label className="mt-3 flex items-start gap-2 text-sm text-slate-800">
              <input
                type="checkbox"
                className="mt-1"
                checked={confirmed}
                onChange={(e) => setConfirmed(e.target.checked)}
              />
              I have checked the matches above and this is a different person.
            </label>
          )}
          {blocked && (
            <label className="mt-3 block text-sm text-slate-800">
              Reason for registering anyway (at least 10 characters). The medical records team will review it.
              <textarea
                className={inputClass + ' mt-1'}
                rows={2}
                value={overrideReason}
                onChange={(e) => setOverrideReason(e.target.value)}
              />
            </label>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="rounded bg-white p-6 shadow">
        <h3 className="mb-3 text-sm font-semibold uppercase tracking-wide text-slate-500">
          Personal details
        </h3>
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="text-sm text-slate-700">
            Given name *
            <input
              className={inputClass}
              required
              maxLength={100}
              value={givenName}
              onChange={(e) => setGivenName(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            Family name
            <input
              className={inputClass}
              maxLength={100}
              value={familyName}
              onChange={(e) => setFamilyName(e.target.value)}
            />
          </label>

          <div className="text-sm text-slate-700">
            <div className="mb-1 flex gap-4">
              <label className="flex items-center gap-1">
                <input
                  type="radio"
                  name="dobMode"
                  checked={dobMode === 'dob'}
                  onChange={() => setDobMode('dob')}
                />
                Date of birth *
              </label>
              <label className="flex items-center gap-1">
                <input
                  type="radio"
                  name="dobMode"
                  checked={dobMode === 'age'}
                  onChange={() => setDobMode('age')}
                />
                Only age known
              </label>
            </div>
            {dobMode === 'dob' ? (
              <input
                className={inputClass}
                type="date"
                max={new Date().toISOString().slice(0, 10)}
                value={dob}
                onChange={(e) => setDob(e.target.value)}
              />
            ) : (
              <input
                className={inputClass}
                type="number"
                min={0}
                max={130}
                placeholder="Age in years"
                value={age}
                onChange={(e) => setAge(e.target.value)}
              />
            )}
          </div>

          <label className="text-sm text-slate-700">
            Gender *
            <select
              className={inputClass}
              value={gender}
              onChange={(e) => setGender(e.target.value as Gender | '')}
            >
              <option value="">Select...</option>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
              <option value="UNKNOWN">Unknown</option>
            </select>
          </label>

          <label className="text-sm text-slate-700">
            Blood group
            <select
              className={inputClass}
              value={bloodGroup}
              onChange={(e) => setBloodGroup(e.target.value)}
            >
              <option value="">Not known</option>
              {BLOOD_GROUPS.map((g) => (
                <option key={g} value={g}>
                  {g}
                </option>
              ))}
            </select>
          </label>
        </div>

        <h3 className="mb-3 mt-6 text-sm font-semibold uppercase tracking-wide text-slate-500">
          Contact
        </h3>
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="text-sm text-slate-700">
            <label>
              Mobile number
              <input
                className={inputClass}
                inputMode="tel"
                placeholder="10-digit mobile"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
              />
            </label>
            <label className="mt-1 flex items-center gap-2 text-xs text-slate-600">
              <input
                type="checkbox"
                checked={phoneDeclined}
                onChange={(e) => setPhoneDeclined(e.target.checked)}
              />
              Patient declined to give a number
            </label>
          </div>
          <label className="text-sm text-slate-700">
            Email
            <input
              className={inputClass}
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700 sm:col-span-2">
            Address
            <input
              className={inputClass}
              maxLength={255}
              value={addressLine}
              onChange={(e) => setAddressLine(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            City
            <input
              className={inputClass}
              maxLength={100}
              value={city}
              onChange={(e) => setCity(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            State
            <input
              className={inputClass}
              maxLength={100}
              value={stateName}
              onChange={(e) => setStateName(e.target.value)}
            />
          </label>
          <label className="text-sm text-slate-700">
            Pin code
            <input
              className={inputClass}
              inputMode="numeric"
              pattern="[0-9]{6}"
              title="6 digits"
              maxLength={6}
              value={pinCode}
              onChange={(e) => setPinCode(e.target.value)}
            />
          </label>
        </div>

        <div className="mt-6 flex gap-2">
          <button
            type="submit"
            disabled={!canSubmit}
            className="rounded bg-teal-700 px-4 py-2 text-sm font-medium text-white hover:bg-teal-800 disabled:opacity-60"
          >
            {busy
              ? 'Saving...'
              : blocked
                ? 'Register anyway'
                : warned
                  ? 'Register as a different person'
                  : 'Register patient'}
          </button>
          <Link
            to="/patients"
            className="rounded border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </Link>
        </div>
      </form>
    </div>
  )
}
