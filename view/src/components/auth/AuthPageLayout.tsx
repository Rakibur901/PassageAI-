import {
  CheckCircleIcon,
  GaugeIcon,
  MagicWandIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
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
import { ThemeToggle } from '@/components/ui/theme-toggle'

interface AuthPageLayoutProps {
  title: string
  description: string
  children: ReactNode
  footer: ReactNode
}

const highlights = [
  'One master profile reused across every university & scholarship',
  'AI-assisted SOPs, cover letters, and mock visa interviews',
  'Transparent 0–100 readiness scores and proof-of-funds checks',
]

export function AuthPageLayout({
  title,
  description,
  children,
  footer,
}: AuthPageLayoutProps) {
  return (
    <main className="bg-background min-h-svh lg:grid lg:grid-cols-[1.05fr_1fr]">
      {/* Brand showcase panel (desktop) */}
      <aside className="relative hidden flex-col justify-between overflow-hidden bg-gradient-to-br from-indigo-700 via-brand-600 to-slate-950 p-12 text-white lg:flex">
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0 opacity-15 [background-image:linear-gradient(to_right,white_1px,transparent_1px),linear-gradient(to_bottom,white_1px,transparent_1px)] [background-size:38px_38px]"
        />
        <div
          aria-hidden
          className="pointer-events-none absolute -top-24 -right-24 size-96 rounded-full bg-sky-400/20 blur-3xl"
        />

        <Link
          to="/"
          className="relative inline-flex w-fit items-center gap-3 rounded-lg outline-none focus-visible:ring-2 focus-visible:ring-white/70 focus-visible:ring-offset-2 focus-visible:ring-offset-indigo-700"
        >
          <PassageMark className="size-10 bg-white/15 bg-none text-white ring-1 ring-white/25" />
          <span className="heading-6 text-white">
            Passage<span className="text-sky-200">AI</span>
          </span>
        </Link>

        <div className="relative max-w-md space-y-7">
          <div className="space-y-3">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/12 px-3 py-1 text-xs font-semibold text-white ring-1 ring-white/20">
              <SparkleIcon weight="fill" className="size-3.5 text-sky-200" />
              Global student workspace
            </span>
            <p className="heading-3 text-balance text-white">
              Plan the whole path, not just the essay.
            </p>
          </div>

          <ul className="space-y-3">
            {highlights.map((item) => (
              <li key={item} className="flex items-start gap-3">
                <CheckCircleIcon
                  weight="fill"
                  aria-hidden
                  className="mt-0.5 size-5 shrink-0 text-emerald-300"
                />
                <span className="text-sm/relaxed text-white/85">{item}</span>
              </li>
            ))}
          </ul>

          {/* Glassmorphic mini workspace preview */}
          <div className="grid grid-cols-2 gap-3 rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur-md">
            <div className="space-y-1">
              <div className="flex items-center gap-1.5 text-xs text-sky-200">
                <GaugeIcon weight="duotone" className="size-4" />
                Readiness Engine
              </div>
              <p className="text-lg font-bold text-white">0–100 Score</p>
              <p className="text-xs text-white/70">Docs, tests &amp; funds checked</p>
            </div>
            <div className="space-y-1 border-l border-white/15 pl-3">
              <div className="flex items-center gap-1.5 text-xs text-sky-200">
                <MagicWandIcon weight="duotone" className="size-4" />
                AI Studio
              </div>
              <p className="text-lg font-bold text-white">SOP &amp; Visa</p>
              <p className="text-xs text-white/70">Grounded in your facts</p>
            </div>
          </div>
        </div>

        <p className="relative text-xs text-white/60">
          Private by default · Browse universities &amp; scholarships freely anytime.
        </p>
      </aside>

      {/* Form column */}
      <div className="relative flex min-h-svh flex-col items-center justify-center px-4 py-12 sm:px-6">
        <div className="absolute top-4 right-4 flex items-center gap-2">
          <Link
            to="/universities"
            className="text-muted-foreground hover:text-foreground hidden text-xs font-medium transition-colors sm:inline"
          >
            Browse catalogs
          </Link>
          <ThemeToggle />
        </div>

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

          <Card className="border-border/80">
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
