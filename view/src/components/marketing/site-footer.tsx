import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'

export function SiteFooter() {
  return (
    <footer className="border-border/70 border-t">
      <div className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-10 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <div className="space-y-2">
          <Logo />
          <p className="caption-2 text-muted-foreground max-w-sm">
            An application workspace for students planning to study abroad.
            Built as a CSE470 course project at BRAC University.
          </p>
        </div>

        <nav aria-label="Legal" className="flex flex-wrap items-center gap-4">
          <a
            href="#top"
            className="text-muted-foreground hover:text-foreground text-sm transition-colors duration-300"
          >
            Back to top
          </a>
          <Link
            to="/privacy"
            className="text-muted-foreground hover:text-foreground text-sm transition-colors duration-300"
          >
            Privacy
          </Link>
          <Link
            to="/terms"
            className="text-muted-foreground hover:text-foreground text-sm transition-colors duration-300"
          >
            Terms
          </Link>
        </nav>
      </div>
    </footer>
  )
}
