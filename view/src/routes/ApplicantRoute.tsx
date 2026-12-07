import { Navigate, Outlet } from 'react-router-dom'

import { useAuth } from '@/hooks/useAuth'

/** Admin accounts use the console, not the applicant dashboard or profile. */
export function ApplicantRoute() {
  const { user } = useAuth()

  if (user?.role === 'ADMIN') {
    return <Navigate to="/admin" replace />
  }

  return <Outlet />
}
