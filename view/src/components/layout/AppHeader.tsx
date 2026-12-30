import {
  BellIcon,
  SidebarSimpleIcon,
  SignOutIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'

import { listReminders } from '@/api/reminders'
import { Logo } from '@/components/brand/logo'
import { AppSidebar } from '@/components/layout/AppSidebar'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/hooks/useAuth'
import { cn } from '@/lib/utils'

/**
 * Core destinations stay in the top bar. Everything else moved into the
 * drawer (AppSidebar) so the bar holds a handful of links on a wide screen and
 * only the essentials on a phone.
 */
const applicantCoreNavItems = [
  { to: '/tracking', label: 'Applications' },
  { to: '/documents', label: 'Documents' },
  { to: '/universities', label: 'Universities' },
  { to: '/scholarships', label: 'Scholarships' },
]

const adminCoreNavItems = [
  { to: '/universities', label: 'Universities' },
  { to: '/scholarships', label: 'Scholarships' },
  { to: '/careers', label: 'Careers' },
  { to: '/hospitals', label: 'Hospitals' },
]

function navLinkClass({ isActive }: { isActive: boolean }) {
  return cn(
    'inline-flex h-9 items-center rounded-lg px-3 text-sm font-medium transition-colors duration-300 ease-brand',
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
  const [menuOpen, setMenuOpen] = useState(false)
  const coreNavItems =
    !user || user.role === 'ADMIN' ? adminCoreNavItems : applicantCoreNavItems

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <>
      <header className="bg-background/80 sticky top-0 z-30 border-b border-border/70 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center gap-2 px-4 sm:px-6">
          {user ? (
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              aria-label="Open menu"
              aria-expanded={menuOpen}
              aria-controls="app-sidebar"
              onClick={() => setMenuOpen(true)}
            >
              <SidebarSimpleIcon className="size-5" />
            </Button>
          ) : null}

          <Logo
            to={!user ? '/' : user.role === 'ADMIN' ? '/admin' : '/dashboard'}
          />

          <nav
            aria-label="Main"
            className="ml-2 hidden items-center gap-1 lg:flex"
          >
            {coreNavItems.map((item) => (
              <NavLink key={item.to} to={item.to} className={navLinkClass}>
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div className="ml-auto flex items-center gap-1 sm:gap-2">
            {user ? (
              <>
                {user.role === 'APPLICANT' ? <ReminderBell /> : null}

                <NavLink
                  to="/profile"
                  aria-label="Your profile"
                  className={({ isActive }) =>
                    cn(
                      'bg-brand-600 flex size-8 items-center justify-center rounded-full text-sm font-semibold text-white',
                      'transition-shadow duration-300 ease-brand outline-none',
                      'focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                      isActive && 'ring-2 ring-brand-200 ring-offset-2',
                    )
                  }
                >
                  {initials(user.email)}
                </NavLink>

                <Button
                  variant="ghost"
                  size="sm"
                  onClick={handleLogout}
                  aria-label="Log out"
                  className="max-sm:hidden"
                >
                  <SignOutIcon className="size-4" />
                  <span className="hidden sm:inline">Log out</span>
                </Button>
              </>
            ) : (
              <>
                <Button asChild variant="ghost" size="sm">
                  <Link to="/login">Sign in</Link>
                </Button>
                <Button asChild size="sm">
                  <Link to="/register">Get started</Link>
                </Button>
              </>
            )}
          </div>
        </div>
      </header>

      {user ? (
        <AppSidebar open={menuOpen} onClose={() => setMenuOpen(false)} />
      ) : null}
    </>
  )
}
