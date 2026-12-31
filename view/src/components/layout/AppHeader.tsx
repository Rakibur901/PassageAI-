import {
  BellIcon,
  MagnifyingGlassIcon,
  SidebarSimpleIcon,
  SignOutIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'

import { listReminders } from '@/api/reminders'
import { Logo } from '@/components/brand/logo'
import { AppSidebar } from '@/components/layout/AppSidebar'
import { openCommandPalette } from '@/components/layout/CommandPalette'
import { Button } from '@/components/ui/button'
import { LanguageToggle } from '@/components/ui/language-toggle'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { useI18n, type TranslationKey } from '@/context/i18n-context'
import { useAuth } from '@/hooks/useAuth'
import { cn } from '@/lib/utils'

const applicantCoreNavItems: Array<{ to: string; labelKey: TranslationKey }> = [
  { to: '/dashboard', labelKey: 'nav.dashboard' },
  { to: '/tracking', labelKey: 'nav.applications' },
  { to: '/documents', labelKey: 'nav.documents' },
  { to: '/universities', labelKey: 'nav.universities' },
  { to: '/scholarships', labelKey: 'nav.scholarships' },
]

const adminCoreNavItems: Array<{ to: string; labelKey: TranslationKey }> = [
  { to: '/universities', labelKey: 'nav.universities' },
  { to: '/scholarships', labelKey: 'nav.scholarships' },
  { to: '/tools', labelKey: 'nav.toolkit' },
  { to: '/careers', labelKey: 'nav.careers' },
  { to: '/hospitals', labelKey: 'nav.hospitals' },
]

function navLinkClass({ isActive }: { isActive: boolean }) {
  return cn(
    'inline-flex h-9 items-center rounded-lg px-3 text-sm font-medium transition-colors duration-200',
    'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
    isActive
      ? 'bg-brand-50 text-brand-700 font-semibold'
      : 'text-muted-foreground hover:bg-muted hover:text-foreground',
  )
}

function initials(email: string | undefined) {
  if (!email) {
    return '·'
  }
  return email.slice(0, 1).toUpperCase()
}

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
      aria-label={unread > 0 ? `Reminders, ${unread} unread` : 'Reminders'}
      className={({ isActive }) =>
        cn(
          'relative flex size-9 items-center justify-center rounded-lg transition-colors duration-200',
          'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
          isActive
            ? 'bg-brand-50 text-brand-700'
            : 'text-muted-foreground hover:bg-muted hover:text-foreground',
        )
      }
    >
      <BellIcon weight="duotone" className="size-5" aria-hidden />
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
  const { t } = useI18n()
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
      <header className="bg-background/85 sticky top-0 z-30 border-b border-border/80 backdrop-blur-xl">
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
              <SidebarSimpleIcon weight="duotone" className="size-5" />
            </Button>
          ) : null}

          <Logo
            to={!user ? '/' : user.role === 'ADMIN' ? '/admin' : '/dashboard'}
          />

          <nav
            aria-label="Main"
            className="ml-3 hidden items-center gap-0.5 lg:flex"
          >
            {coreNavItems.map((item) => (
              <NavLink key={item.to} to={item.to} className={navLinkClass}>
                {t(item.labelKey)}
              </NavLink>
            ))}
          </nav>

          <div className="ml-auto flex items-center gap-1.5 sm:gap-2">
            <Button
              type="button"
              variant="ghost"
              size="sm"
              onClick={openCommandPalette}
              aria-label="Quick search (Ctrl+K)"
              className="text-muted-foreground hidden items-center gap-1.5 sm:inline-flex"
            >
              <MagnifyingGlassIcon className="size-4" aria-hidden />
              <span className="hidden text-xs xl:inline">{t('nav.search')}</span>
              <kbd className="border-border bg-muted rounded border px-1.5 py-0.5 text-[10px] font-semibold">
                Ctrl K
              </kbd>
            </Button>
            {user?.role === 'APPLICANT' ? (
              <NavLink
                to="/document-generator"
                className={({ isActive }) =>
                  cn(
                    'hidden items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs font-semibold transition-all duration-200 md:inline-flex',
                    isActive
                      ? 'border-brand-200 bg-brand-100 text-brand-700'
                      : 'border-brand-200/80 bg-brand-50/70 text-brand-700 hover:bg-brand-100',
                  )
                }
              >
                <SparkleIcon weight="fill" className="size-3.5" />
                {t('nav.aiStudio')}
              </NavLink>
            ) : null}

            <LanguageToggle />
            <ThemeToggle />

            {user ? (
              <>
                {user.role === 'APPLICANT' ? <ReminderBell /> : null}

                <NavLink
                  to="/profile"
                  aria-label="Your profile"
                  className={({ isActive }) =>
                    cn(
                      'flex size-8 items-center justify-center rounded-full bg-gradient-to-br from-indigo-600 to-sky-600 text-sm font-semibold text-white shadow-xs',
                      'transition-shadow duration-200 outline-none',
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
                  <span className="hidden sm:inline">{t('nav.logout')}</span>
                </Button>
              </>
            ) : (
              <>
                <Button asChild variant="ghost" size="sm">
                  <Link to="/login">{t('nav.signIn')}</Link>
                </Button>
                <Button asChild size="sm">
                  <Link to="/register">{t('nav.getStarted')}</Link>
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
