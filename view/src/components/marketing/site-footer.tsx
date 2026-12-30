import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'

export function SiteFooter() {
  return (
    <footer className="border-border/70 bg-sand-50/60 border-t">
      <div className="mx-auto grid max-w-6xl gap-10 px-4 py-14 sm:grid-cols-2 sm:px-6 lg:grid-cols-[1.6fr_1fr_1fr_1fr]">
        <div className="space-y-3">
          <Logo />
          <p className="caption-2 text-muted-foreground max-w-xs leading-relaxed">
            An intelligent workspace helping international students discover programs,
            prepare documents, verify visa readiness, and plan arrival with confidence.
          </p>
        </div>

        <div className="space-y-3">
          <p className="caption-3 text-foreground uppercase tracking-wider">Explore</p>
          <ul className="space-y-2 text-sm">
            <li>
              <Link
                to="/universities"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Universities
              </Link>
            </li>
            <li>
              <Link
                to="/scholarships"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Scholarships
              </Link>
            </li>
            <li>
              <Link
                to="/careers"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Career outlook
              </Link>
            </li>
            <li>
              <Link
                to="/hospitals"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Hospitals
              </Link>
            </li>
          </ul>
        </div>

        <div className="space-y-3">
          <p className="caption-3 text-foreground uppercase tracking-wider">Workspace</p>
          <ul className="space-y-2 text-sm">
            <li>
              <Link
                to="/register"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Create account
              </Link>
            </li>
            <li>
              <Link
                to="/login"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Sign in
              </Link>
            </li>
            <li>
              <Link
                to="/forgot-password"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Reset password
              </Link>
            </li>
          </ul>
        </div>

        <div className="space-y-3">
          <p className="caption-3 text-foreground uppercase tracking-wider">Legal</p>
          <ul className="space-y-2 text-sm">
            <li>
              <Link
                to="/privacy"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Privacy policy
              </Link>
            </li>
            <li>
              <Link
                to="/terms"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Terms of service
              </Link>
            </li>
            <li>
              <a
                href="#top"
                className="text-muted-foreground hover:text-foreground transition-colors"
              >
                Back to top
              </a>
            </li>
          </ul>
        </div>
      </div>

      <div className="border-border/70 border-t">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-4 py-5 sm:px-6">
          <p className="caption-5 text-muted-foreground">
            © {new Date().getFullYear()} PassageAI. Built for international students everywhere.
          </p>
          <p className="caption-5 text-muted-foreground">
            Private by design · Free to use
          </p>
        </div>
      </div>
    </footer>
  )
}
