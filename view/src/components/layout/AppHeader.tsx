import { BellIcon, SignOutIcon } from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'

import { listReminders } from '@/api/reminders'
import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/hooks/useAuth'
import { cn } from '@/lib/utils'

const baseNavItems = [
  { to: '/dashboard', label: 'Dashboard', hideOnMobile: true },
  { to: '/universities', label: 'Universities', hideOnMobile: false },
  { to: '/scholarships', label: 'Scholarships', hideOnMobile: false },
  { to: '/careers', label: 'Careers', hideOnMobile: false },
  { to: '/hospitals', label: 'Hospitals', hideOnMobile: false },
  { to: '/profile', label: 'Profile', hideOnMobile: false },
]

const documentNavItem = {
  to: '/documents',
  label: 'Documents',
  hideOnMobile: false,
}

const timelineNavItem = {
  to: '/timeline',
  label: 'Timeline',
  hideOnMobile: true,
}

const trackingNavItem = {
  to: '/tracking',
  label: 'Tracking',
  hideOnMobile: true,
}

const appointmentsNavItem = {
  to: '/appointments',
  label: 'Appointments',
  hideOnMobile: true,
}

const documentCheckNavItem = {
  to: '/document-check',
  label: 'Document check',
  hideOnMobile: true,
}

const applicantNavItems = [
  baseNavItems[0],
  timelineNavItem,
  trackingNavItem,
  appointmentsNavItem,
  ...baseNavItems.slice(1),
  documentNavItem,
  documentCheckNavItem,
]

const adminNavItems = [
  ...baseNavItems,
  { to: '/admin', label: 'Admin', hideOnMobile: true },
]

function navLinkClass({ isActive }: { isActive: boolean }) {
  return cn(
    'relative inline-flex h-9 items-center gap-2 rounded-lg px-3 text-sm font-medium transition-colors duration-300 ease-brand',
    'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
    isActive
      ? 'bg-brand-50 text-brand-700'
      : 'text-muted-foreground hover:bg-muted hover:text-foreground',
  )
}

function initials(email: string | undefined) {
  if (!email) {
    return '·'
  }
  return email.slice(0, 1).toUpperCase()
}

/** Unread reminder count for applicants, refreshed every minute. */
function ReminderBell() {
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    let active = true

    function load() {
      listReminders(0, 1, 'SENT')
        .then((page) => {
          if (active) {
            setUnread(page.totalItems)
          }
        })
        .catch(() => {
          // The bell is a convenience; the page shows the real error.
        })
    }

    load()
    const interval = window.setInterval(load, 60_000)

    return () => {
      active = false
      window.clearInterval(interval)
    }
  }, [])

  return (
    <NavLink
      to="/reminders"
      aria-label={
        unread > 0 ? `Reminders, ${unread} unread` : 'Reminders'
      }
      className={({ isActive }) =>
        cn(
          'relative flex size-9 items-center justify-center rounded-lg transition-colors duration-300 ease-brand',
          'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
          isActive
            ? 'bg-brand-50 text-brand-700'
            : 'text-muted-foreground hover:bg-muted hover:text-foreground',
        )
      }
    >
      <BellIcon className="size-5" aria-hidden />
      {unread > 0 ? (
        <span className="bg-destructive absolute -top-0.5 -right-0.5 flex min-w-4.5 items-center justify-center rounded-full px-1 text-[10px] font-semibold text-white">
          {unread > 9 ? '9+' : unread}
        </span>
      ) : null}
    </NavLink>
  )
}

export function AppHeader() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const navItems = user?.role === 'ADMIN' ? adminNavItems : applicantNavItems

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <header className="bg-background/80 sticky top-0 z-30 border-b border-border/70 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-3 px-4 sm:px-6">
        <Logo to="/dashboard" />

        <nav aria-label="Main" className="flex items-center gap-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={(state) =>
                cn(
                  navLinkClass(state),
                  item.hideOnMobile && 'max-sm:hidden',
                )
              }
            >
              {({ isActive }) => (
                <>
                  {item.label}
                  <span
                    aria-hidden
                    className={cn(
                      'size-1.5 rounded-full transition-opacity duration-300',
                      isActive ? 'bg-brand-600 opacity-100' : 'opacity-0',
                    )}
                  />
                </>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          {user?.role === 'APPLICANT' ? <ReminderBell /> : null}

          <span className="hidden items-center gap-2 sm:flex">
            <span
              className="bg-brand-600 flex size-8 items-center justify-center rounded-full text-sm font-semibold text-white"
              aria-hidden
            >
              {initials(user?.email)}
            </span>
            <span className="text-muted-foreground hidden max-w-40 truncate text-sm md:block">
              {user?.email}
            </span>
          </span>

          <Button
            variant="outline"
            size="sm"
            onClick={handleLogout}
            aria-label="Log out"
          >
            <SignOutIcon className="size-4" />
            <span className="hidden sm:inline">Log out</span>
          </Button>
        </div>
      </div>
    </header>
  )
}
