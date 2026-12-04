import { ArrowRightIcon } from '@phosphor-icons/react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/hooks/useAuth'

const sections = [
  { href: '#features', label: 'Features' },
  { href: '#how-it-works', label: 'How it works' },
  { href: '#faq', label: 'FAQ' },
]

/**
 * Floating navigation: a compact bar lifted off the top edge, translucent over
 * a blur, sized to its content (DESIGN.md, B7).
 */
export function SiteHeader() {
  const { isAuthenticated } = useAuth()

  return (
    <div className="sticky top-4 z-40 px-4">
      <header className="border-border/70 bg-background/75 mx-auto flex max-w-3xl items-center justify-between gap-4 rounded-2xl border px-3 py-2 shadow-sm backdrop-blur-md sm:px-4">
        <Logo />

        <nav aria-label="Sections" className="hidden items-center gap-1 md:flex">
          {sections.map((section) => (
            <a
              key={section.href}
              href={section.href}
              className="text-muted-foreground hover:bg-muted hover:text-foreground rounded-lg px-3 py-2 text-sm font-medium transition-colors duration-300 ease-brand"
            >
              {section.label}
            </a>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          {isAuthenticated ? (
            <Button asChild size="sm">
              <Link to="/dashboard">
                Dashboard
                <ArrowRightIcon className="size-4" />
              </Link>
            </Button>
          ) : (
            <>
              <Button variant="ghost" size="sm" asChild className="hidden sm:inline-flex">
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
