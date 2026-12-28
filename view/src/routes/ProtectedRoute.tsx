import { Navigate, Outlet, useLocation } from 'react-router-dom'

import { PageSkeleton } from '@/components/layout/PageSkeleton'
import { useAuth } from '@/hooks/useAuth'

export function ProtectedRoute() {
  const { token, isLoading } = useAuth()
  const location = useLocation()

  if (isLoading) {
    return <PageSkeleton />
  }

  if (!token) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  return <Outlet />
}
