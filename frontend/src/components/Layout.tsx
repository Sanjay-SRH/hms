import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

interface MenuItem {
  to: string
  label: string
  permission?: string
}

const MENU: MenuItem[] = [
  { to: '/', label: 'Dashboard' },
  { to: '/patients', label: 'Patients', permission: 'PATIENT_SEARCH'},
  { to: '/users', label: 'Users', permission: 'USER_MANAGE' },
  { to: '/audit', label: 'Audit log', permission: 'AUDIT_READ' },
]

export default function Layout() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()

  if (!session) return null

  const visible = MENU.filter(
    (item) => !item.permission || session.permissions.includes(item.permission),
  )

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen flex-col bg-slate-100">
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

      <div className="flex flex-1">
        <nav className="w-56 shrink-0 bg-white p-4 shadow-sm">
          <ul className="space-y-1">
            {visible.map((item) => (
              <li key={item.to}>
                <NavLink
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    'block rounded px-3 py-2 text-sm font-medium ' +
                    (isActive
                      ? 'bg-teal-100 text-teal-800'
                      : 'text-slate-700 hover:bg-slate-100')
                  }
                >
                  {item.label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>

        <main className="flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
