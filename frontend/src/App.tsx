import { Navigate, Route, Routes } from 'react-router-dom'
import type { ReactNode } from 'react'
import { useAuth } from './auth/AuthContext'
import { RequirePermission } from './auth/RequirePermission'
import Layout from './components/Layout'
import LoginPage from './pages/LoginPage'
import HomePage from './pages/HomePage'
import UsersPage from './pages/UsersPage'
import AuditPage from './pages/AuditPage'
import PatientsPage from './pages/PatientsPage'
import NewPatientPage from './pages/NewPatientPage'
import PatientDetailPage from './pages/PatientDetailPage'

function RequireAuth({ children }: { children: ReactNode }) {
  const { session } = useAuth()
  if (!session) return <Navigate to="/login" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        element={
          <RequireAuth>
            <Layout />
          </RequireAuth>
        }
      >
        <Route path="/" element={<HomePage />} />
        <Route
          path="/patients"
          element={
            <RequirePermission permission="PATIENT_SEARCH">
              <PatientsPage />
            </RequirePermission>
          }
        />
        <Route
          path="/patients/new"
          element={
            <RequirePermission permission="PATIENT_CREATE">
              <NewPatientPage />
            </RequirePermission>
          }
        />
        <Route
          path="/patients/:id"
          element={
            <RequirePermission permission="PATIENT_READ">
              <PatientDetailPage />
            </RequirePermission>
          }
        />
        <Route
          path="/users"
          element={
            <RequirePermission permission="USER_MANAGE">
              <UsersPage />
            </RequirePermission>
          }
        />
        <Route
          path="/audit"
          element={
            <RequirePermission permission="AUDIT_READ">
              <AuditPage />
            </RequirePermission>
          }
        />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
