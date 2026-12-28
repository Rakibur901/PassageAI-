import {
  AirplaneLandingIcon,
  AirplaneTakeoffIcon,
  BellIcon,
  BriefcaseIcon,
  CalculatorIcon,
  CalendarCheckIcon,
  ChartLineUpIcon,
  ChatCircleTextIcon,
  CheckCircleIcon,
  CurrencyCircleDollarIcon,
  DatabaseIcon,
  FilesIcon,
  GraduationCapIcon,
  GaugeIcon,
  HospitalIcon,
  HouseIcon,
  ListChecksIcon,
  MagicWandIcon,
  PiggyBankIcon,
  SealCheckIcon,
  ShieldCheckIcon,
  ShieldWarningIcon,
  SignOutIcon,
  UserCircleIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useRef } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/hooks/useAuth'
import { cn } from '@/lib/utils'

interface MenuItem {
  to: string
  label: string
  icon: typeof HouseIcon
}

const workspaceItems: MenuItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: HouseIcon },
  { to: '/tracking', label: 'Applications', icon: ListChecksIcon },
  { to: '/financial-plan', label: 'Financial plan', icon: CalculatorIcon },
  { to: '/financial-assessment', label: 'Proof of funds', icon: PiggyBankIcon },
  { to: '/readiness', label: 'Readiness', icon: GaugeIcon },
  { to: '/visa-risk', label: 'Visa risk', icon: ShieldWarningIcon },
  { to: '/readiness-review', label: 'Final review', icon: SealCheckIcon },
  { to: '/interview', label: 'Mock interview', icon: ChatCircleTextIcon },
  { to: '/timeline', label: 'Timeline', icon: ChartLineUpIcon },
  { to: '/documents', label: 'Documents', icon: FilesIcon },
  { to: '/document-check', label: 'Document check', icon: CheckCircleIcon },
  {
    to: '/document-generator',
    label: 'Document generator',
    icon: MagicWandIcon,
  },
  { to: '/departure', label: 'Departure plan', icon: AirplaneTakeoffIcon },
  { to: '/arrival', label: 'Arrival plan', icon: AirplaneLandingIcon },
  { to: '/reminders', label: 'Reminders', icon: BellIcon },
  { to: '/appointments', label: 'Appointments', icon: CalendarCheckIcon },
]

const accountItems: MenuItem[] = [
  { to: '/profile', label: 'Profile', icon: UserCircleIcon },
]

const exploreItems: MenuItem[] = [
  { to: '/universities', label: 'Universities', icon: GraduationCapIcon },
  { to: '/scholarships', label: 'Scholarships', icon: CurrencyCircleDollarIcon },
  { to: '/careers', label: 'Careers', icon: BriefcaseIcon },
  { to: '/hospitals', label: 'Hospitals', icon: HospitalIcon },
]

interface AppSidebarProps {
  open: boolean
  onClose: () => void
}

/**
 * Navigation drawer. Everything that is not a core destination lives here so
 * the top bar stays quiet (DESIGN.md §10). Escape, the backdrop, a second
 * click on the trigger and picking a destination all close it.
 */
export function AppSidebar({ open, onClose }: AppSidebarProps) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const panelRef = useRef<HTMLDivElement>(null)
  const closeRef = useRef<HTMLButtonElement>(null)
  const onCloseRef = useRef(onClose)

  useEffect(() => {
    onCloseRef.current = onClose
  })

  useEffect(() => {
    if (!open) {
      return
    }

    const restore = document.activeElement
    closeRef.current?.focus()

    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onCloseRef.current()
      }
    }

    document.addEventListener('keydown', handleKeyDown)

    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = previousOverflow
      if (restore instanceof HTMLElement) {
        restore.focus()
      }
    }
  }, [open])

  function handleLogout() {
    onClose()
    logout()
    navigate('/login', { replace: true })
  }

  if (!open) {
    return null
  }

  const groups =
    user?.role === 'ADMIN'
      ? [
          {
            title: 'Admin',
            items: [
              {
                to: '/admin',
                label: 'Admin dashboard',
                icon: ShieldCheckIcon,
              },
              {
                to: '/admin/sources',
                label: 'Data sources',
                icon: DatabaseIcon,
              },
              {
                to: '/admin/verification',
                label: 'Verification',
                icon: SealCheckIcon,
              },
            ] satisfies MenuItem[],
          },
          { title: 'Reference data', items: exploreItems },
        ]
      : [
          { title: 'Workspace', items: workspaceItems },
          { title: 'Explore', items: exploreItems },
          { title: 'Account', items: accountItems },
        ]

  return (
    <div className="fixed inset-0 z-50">
      <button
        type="button"
        aria-label="Close menu"
        tabIndex={-1}
        onClick={onClose}
        className="drawer-backdrop bg-foreground/25 absolute inset-0 backdrop-blur-[2px]"
      />

      <div
        id="app-sidebar"
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-label="Menu"
        className="drawer-panel bg-background absolute inset-y-0 left-0 flex w-[min(20rem,85vw)] flex-col border-r border-border/70 shadow-[0_24px_60px_-30px_rgb(23_20_60/0.35)]"
      >
        <div className="flex h-16 shrink-0 items-center justify-between border-b border-border/70 px-4">
          <Logo to={user?.role === 'ADMIN' ? '/admin' : '/dashboard'} />
          <Button
            ref={closeRef}
            type="button"
            variant="ghost"
            size="icon-sm"
            aria-label="Close menu"
            onClick={onClose}
          >
            <XIcon className="size-5" />
          </Button>
        </div>

        <nav
          aria-label="All sections"
          className="flex-1 space-y-6 overflow-y-auto px-3 py-6"
        >
          {groups.map((group) => (
            <div key={group.title}>
              <p className="caption-3 text-muted-foreground px-3">
                {group.title}
              </p>
              <ul className="mt-2 space-y-0.5">
                {group.items.map((item) => (
                  <li key={item.to}>
                    <NavLink
                      to={item.to}
                      end
                      onClick={onClose}
                      className={({ isActive }) =>
                        cn(
                          'flex items-center gap-3 rounded-lg px-3 py-2.5 body-5 transition-colors duration-300 ease-brand',
                          'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                          isActive
                            ? 'bg-brand-50 text-brand-700'
                            : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                        )
                      }
                    >
                      <item.icon
                        weight="duotone"
                        className="size-5 shrink-0"
                        aria-hidden
                      />
                      {item.label}
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>

        <div className="border-t border-border/70 p-3">
          <div className="bg-sand-50 flex items-center gap-3 rounded-lg p-3">
            <span
              className="bg-brand-600 flex size-8 shrink-0 items-center justify-center rounded-full text-sm font-semibold text-white"
              aria-hidden
            >
              {(user?.email ?? '·').slice(0, 1).toUpperCase()}
            </span>
            <p className="body-5 min-w-0 flex-1 truncate">{user?.email}</p>
          </div>
          <Button
            type="button"
            variant="outline"
            className="mt-3 w-full justify-start"
            onClick={handleLogout}
          >
            <SignOutIcon className="size-4" />
            Log out
          </Button>
        </div>
      </div>
    </div>
  )
}
