import { ArrowRightIcon } from '@phosphor-icons/react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { useAuth } from '@/hooks/useAuth'

const navLinks = [
  { to: '/universities', label: 'Universities', isRoute: true },
  { to: '/scholarships', label: 'Scholarships', isRoute: true },
  { to: '/careers', label: 'Careers', isRoute: true },
  { to: '#features', label: 'Features', isRoute: false },
  { to: '#how-it-works', label: 'Journey', isRoute: false },
] as const

export function SiteHeader() {
  const { isAuthenticated } = useAuth()

  return (
    <div className="sticky top-3 z-40 px-4">
      <header className="border-border/80 bg-background/80 mx-auto flex max-w-5xl items-center justify-between gap-4 rounded-2xl border px-3.5 py-2 shadow-[0_8px_30px_-14px_rgb(15_23_42/0.18)] backdrop-blur-xl sm:px-5 dark:shadow-[0_12px_36px_-14px_rgb(0_0_0/0.6)]">
        <Logo />

        <nav aria-label="Primary" className="hidden items-center gap-0.5 md:flex">
          {navLinks.map((item) =>
            item.isRoute ? (
              <Link
                key={item.to}
                to={item.to}
                className="text-muted-foreground hover:bg-muted hover:text-foreground rounded-lg px-3 py-1.5 text-sm font-medium transition-colors duration-200"
              >
                {item.label}
              </Link>
            ) : (
              <a
                key={item.to}
                href={item.to}
                className="text-muted-foreground hover:bg-muted hover:text-foreground rounded-lg px-3 py-1.5 text-sm font-medium transition-colors duration-200"
              >
                {item.label}
              </a>
            ),
          )}
        </nav>

        <div className="flex items-center gap-1.5">
          <ThemeToggle />
          {isAuthenticated ? (
            <Button asChild size="sm">
              <Link to="/dashboard">
                Dashboard
                <ArrowRightIcon className="size-4" />
              </Link>
            </Button>
          ) : (
            <>
              <Button
                variant="ghost"
                size="sm"
                asChild
                className="hidden sm:inline-flex"
              >
                <Link to="/login">Log in</Link>
              </Button>
              <Button asChild size="sm">
                <Link to="/register">
                  Get started
                  <ArrowRightIcon className="size-4" />
                </Link>
              </Button>
            </>
          )}
        </div>
      </header>
    </div>
  )
}
