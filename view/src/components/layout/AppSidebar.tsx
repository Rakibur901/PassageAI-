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
  GaugeIcon,
  GraduationCapIcon,
  HospitalIcon,
  HouseIcon,
  ListChecksIcon,
  LockKeyIcon,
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
  badge?: string
}

const overviewItems: MenuItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: HouseIcon },
  { to: '/tracking', label: 'Applications', icon: ListChecksIcon },
  { to: '/timeline', label: 'Timeline', icon: ChartLineUpIcon },
  { to: '/reminders', label: 'Reminders', icon: BellIcon },
]

const aiAndDocItems: MenuItem[] = [
  { to: '/document-generator', label: 'AI Document Studio', icon: MagicWandIcon, badge: 'AI' },
  { to: '/interview', label: 'Mock Visa Interview', icon: ChatCircleTextIcon, badge: 'AI' },
  { to: '/documents', label: 'Documents Vault', icon: FilesIcon },
  { to: '/document-check', label: 'Document Check', icon: CheckCircleIcon },
]

const readinessAndFinanceItems: MenuItem[] = [
  { to: '/readiness', label: 'Readiness Score', icon: GaugeIcon },
  { to: '/visa-risk', label: 'Visa Risk Check', icon: ShieldWarningIcon },
  { to: '/readiness-review', label: 'Final Review', icon: SealCheckIcon },
  { to: '/financial-plan', label: 'Financial Plan', icon: CalculatorIcon },
  { to: '/financial-assessment', label: 'Proof of Funds', icon: PiggyBankIcon },
]

const travelItems: MenuItem[] = [
  { to: '/appointments', label: 'Appointments', icon: CalendarCheckIcon },
  { to: '/departure', label: 'Departure Plan', icon: AirplaneTakeoffIcon },
  { to: '/arrival', label: 'Arrival Plan', icon: AirplaneLandingIcon },
]

const exploreItems: MenuItem[] = [
  { to: '/universities', label: 'Universities', icon: GraduationCapIcon },
  { to: '/scholarships', label: 'Scholarships', icon: CurrencyCircleDollarIcon },
  { to: '/tools', label: 'Quick Toolkit', icon: CalculatorIcon },
  { to: '/careers', label: 'Careers', icon: BriefcaseIcon },
  { to: '/hospitals', label: 'Hospitals', icon: HospitalIcon },
]

const accountItems: MenuItem[] = [
  { to: '/profile', label: 'My Profile', icon: UserCircleIcon },
  { to: '/security', label: 'Security & Privacy', icon: LockKeyIcon },
]

interface AppSidebarProps {
  open: boolean
  onClose: () => void
}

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

  const groups: Array<{ title: string; items: MenuItem[] }> =
    user?.role === 'ADMIN'
      ? [
          {
            title: 'Administration',
            items: [
              { to: '/admin', label: 'Admin Dashboard', icon: ShieldCheckIcon },
              { to: '/admin/sources', label: 'Data Sources', icon: DatabaseIcon },
              { to: '/admin/verification', label: 'Verification', icon: SealCheckIcon },
            ],
          },
          { title: 'Reference Catalogs', items: exploreItems },
          {
            title: 'Account',
            items: [
              { to: '/security', label: 'Security & Privacy', icon: LockKeyIcon },
            ],
          },
        ]
      : [
          { title: 'Overview', items: overviewItems },
          { title: 'AI Studio & Documents', items: aiAndDocItems },
          { title: 'Readiness & Finance', items: readinessAndFinanceItems },
          { title: 'Travel & Schedule', items: travelItems },
          { title: 'Explore Catalogs', items: exploreItems },
          { title: 'Account', items: accountItems },
        ]

  return (
    <div className="fixed inset-0 z-50">
      <button
        type="button"
        aria-label="Close menu"
        tabIndex={-1}
        onClick={onClose}
        className="drawer-backdrop bg-foreground/30 absolute inset-0 backdrop-blur-[3px]"
      />

      <div
        id="app-sidebar"
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-label="Menu"
        className="drawer-panel bg-background absolute inset-y-0 left-0 flex w-[min(20.5rem,86vw)] flex-col border-r border-border/80 shadow-[0_24px_60px_-24px_rgb(15_23_42/0.4)]"
      >
        <div className="flex h-16 shrink-0 items-center justify-between border-b border-border/80 px-4">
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
          className="flex-1 space-y-5 overflow-y-auto px-3 py-5"
        >
          {groups.map((group) => (
            <div key={group.title}>
              <p className="caption-4 text-muted-foreground px-3 uppercase tracking-wider">
                {group.title}
              </p>
              <ul className="mt-1.5 space-y-0.5">
                {group.items.map((item) => (
                  <li key={item.to}>
                    <NavLink
                      to={item.to}
                      end
                      onClick={onClose}
                      className={({ isActive }) =>
                        cn(
                          'flex items-center gap-3 rounded-xl px-3 py-2 body-5 transition-colors duration-200',
                          'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                          isActive
                            ? 'bg-brand-50 text-brand-700 font-semibold'
                            : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                        )
                      }
                    >
                      <item.icon
                        weight="duotone"
                        className="size-5 shrink-0"
                        aria-hidden
                      />
                      <span className="min-w-0 flex-1 truncate">{item.label}</span>
                      {item.badge ? (
                        <span className="bg-brand-100 text-brand-700 rounded-md px-1.5 py-0.5 text-[10px] font-bold">
                          {item.badge}
                        </span>
                      ) : null}
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>

        <div className="border-t border-border/80 p-3">
          <div className="bg-sand-50 flex items-center gap-3 rounded-xl border border-border/70 p-3">
            <span
              className="flex size-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-indigo-600 to-sky-600 text-sm font-semibold text-white"
              aria-hidden
            >
              {(user?.email ?? '·').slice(0, 1).toUpperCase()}
            </span>
            <div className="min-w-0 flex-1">
              <p className="body-5 truncate">{user?.email}</p>
              <p className="caption-5 text-muted-foreground">
                {user?.role === 'ADMIN' ? 'Administrator' : 'Student workspace'}
              </p>
            </div>
          </div>
          <Button
            type="button"
            variant="outline"
            className="mt-2.5 w-full justify-start"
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
