import type { ReactNode } from 'react'
import { useAuth } from './AuthContext'

export function RequirePermission({
    permission,
    children,
}: {
    permission: string
    children: ReactNode
}) {
    const { session } = useAuth()

    if (!session || !session.permissions.includes(permission)) {
        return (
            <div className="rounded bg-white p-6 shadow">
                <h2 className="mb-1 text-xl font-semibold text-red-700">Access denied</h2>
                <p className="text-slate-600">
                    You do not have permission to view this page.
                </p>
            </div>
        )
    }

    return <>{children}</>
}
