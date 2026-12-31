import { ArrowRightIcon } from '@phosphor-icons/react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'
import { LanguageToggle } from '@/components/ui/language-toggle'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { useI18n, type TranslationKey } from '@/context/i18n-context'
import { useAuth } from '@/hooks/useAuth'

const navLinks: ReadonlyArray<{
  to: string
  labelKey: TranslationKey
  isRoute: boolean
}> = [
  { to: '/universities', labelKey: 'nav.universities', isRoute: true },
  { to: '/scholarships', labelKey: 'nav.scholarships', isRoute: true },
  { to: '/tools', labelKey: 'nav.toolkit', isRoute: true },
  { to: '/careers', labelKey: 'nav.careers', isRoute: true },
  { to: '#features', labelKey: 'nav.features', isRoute: false },
]

export function SiteHeader() {
  const { isAuthenticated } = useAuth()
  const { t } = useI18n()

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
                {t(item.labelKey)}
              </Link>
            ) : (
              <a
                key={item.to}
                href={item.to}
                className="text-muted-foreground hover:bg-muted hover:text-foreground rounded-lg px-3 py-1.5 text-sm font-medium transition-colors duration-200"
              >
                {t(item.labelKey)}
              </a>
            ),
          )}
        </nav>

        <div className="flex items-center gap-1.5">
          <LanguageToggle />
          <ThemeToggle />
          {isAuthenticated ? (
            <Button asChild size="sm">
              <Link to="/dashboard">
                {t('nav.dashboard')}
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
                <Link to="/login">{t('nav.login')}</Link>
              </Button>
              <Button asChild size="sm">
                <Link to="/register">
                  {t('nav.getStarted')}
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
