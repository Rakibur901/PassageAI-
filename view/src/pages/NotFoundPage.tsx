import { CompassIcon } from '@phosphor-icons/react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { Button } from '@/components/ui/button'

export function NotFoundPage() {
  return (
    <main className="bg-background flex min-h-svh flex-col">
      <div className="mx-auto flex h-16 w-full max-w-6xl items-center px-4 sm:px-6">
        <Logo />
      </div>

      <section className="flex flex-1 items-center justify-center px-4 py-16">
        <div className="max-w-md text-center">
          <span className="bg-brand-50 text-brand-600 mx-auto flex size-14 items-center justify-center rounded-2xl">
            <CompassIcon weight="duotone" className="size-7" />
          </span>
          <p className="caption-3 text-brand-600 mt-6">Page not found</p>
          <h1 className="heading-4 mt-2">This page took a different route.</h1>
          <p className="body-3 text-muted-foreground mt-3">
            The link may be out of date. The rest of the app is still where you
            left it.
          </p>
          <div className="mt-8 flex flex-col justify-center gap-3 sm:flex-row">
            <Button asChild size="lg">
              <Link to="/">Back to home</Link>
            </Button>
            <Button asChild size="lg" variant="outline">
              <Link to="/dashboard">Go to dashboard</Link>
            </Button>
          </div>
        </div>
      </section>
    </main>
  )
}
