import { CheckCircleIcon } from '@phosphor-icons/react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { PassageMark } from '@/components/brand/passage-mark'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'

interface AuthPageLayoutProps {
  title: string
  description: string
  children: ReactNode
  footer: ReactNode
}

const highlights = [
  'One profile reused across every application',
  'Documents drafted in your own voice',
  'Deadlines, funding and visa prep in one place',
]

export function AuthPageLayout({
  title,
  description,
  children,
  footer,
}: AuthPageLayoutProps) {
  return (
    <main className="bg-background min-h-svh lg:grid lg:grid-cols-2">
      {/* Brand panel, desktop only. Flat surface, no gradient. */}
      <aside className="bg-primary text-primary-foreground relative hidden flex-col justify-between p-12 lg:flex">
        <Link
          to="/"
          className="inline-flex items-center gap-3 rounded-lg outline-none focus-visible:ring-2 focus-visible:ring-white/70 focus-visible:ring-offset-2 focus-visible:ring-offset-primary"
        >
          <PassageMark className="size-10 bg-white/15 text-white" />
          <span className="heading-6">
            Passage<span className="text-white/70">AI</span>
          </span>
        </Link>

        <div className="max-w-md space-y-6">
          <p className="heading-4 text-balance">
            Plan the whole path, not just the essay.
          </p>
          <ul className="space-y-3">
            {highlights.map((item) => (
              <li key={item} className="flex items-start gap-3">
                <CheckCircleIcon
                  weight="fill"
                  aria-hidden
                  className="mt-0.5 size-5 shrink-0 text-white/80"
                />
                <span className="text-base/relaxed text-white/85">{item}</span>
              </li>
            ))}
          </ul>
        </div>

        <p className="text-sm text-white/60">
          A CSE470 course project at BRAC University.
        </p>
      </aside>

      <div className="flex min-h-svh items-center justify-center px-4 py-12 sm:px-6">
        <div className="w-full max-w-md">
          <div className="mb-8 flex justify-center lg:hidden">
            <Link
              to="/"
              className="inline-flex items-center gap-2.5 rounded-lg outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
            >
              <PassageMark className="size-9" />
              <span className="heading-6">
                Passage<span className="text-primary">AI</span>
              </span>
            </Link>
          </div>

          <Card className="border-border/70">
            <CardHeader className="gap-2 pb-2">
              <CardTitle className="heading-5">
                <h1>{title}</h1>
              </CardTitle>
              <CardDescription>{description}</CardDescription>
            </CardHeader>
            <CardContent className="pt-4">{children}</CardContent>
          </Card>

          <p className="text-muted-foreground mt-6 text-center text-sm">
            {footer}
          </p>
        </div>
      </div>
    </main>
  )
}
