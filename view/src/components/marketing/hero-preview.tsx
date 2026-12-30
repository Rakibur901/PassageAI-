import {
  CalendarCheckIcon,
  CheckCircleIcon,
  CurrencyCircleDollarIcon,
  FileTextIcon,
  GaugeIcon,
  GraduationCapIcon,
  MagicWandIcon,
  MicrophoneIcon,
  ShieldCheckIcon,
  SparkleIcon,
  TranslateIcon,
} from '@phosphor-icons/react'
import { useState } from 'react'

import { Badge } from '@/components/ui/badge'
import { Progress } from '@/components/ui/progress'
import { cn } from '@/lib/utils'

type PreviewTab = 'readiness' | 'studio' | 'funding'

const tabs: ReadonlyArray<{
  id: PreviewTab
  label: string
  icon: typeof GaugeIcon
}> = [
  { id: 'readiness', label: 'Readiness & Visa', icon: GaugeIcon },
  { id: 'studio', label: 'AI SOP Studio', icon: MagicWandIcon },
  { id: 'funding', label: 'Scholarships', icon: CurrencyCircleDollarIcon },
]

/**
 * Interactive product workspace preview shown on the landing page.
 * When signed in, reflects the user's real profile completion percentage;
 * for public visitors, demonstrates the workspace capabilities clearly.
 */
export function HeroPreview({
  profileCompletion,
}: {
  profileCompletion: number | null
}) {
  const [activeTab, setActiveTab] = useState<PreviewTab>('readiness')
  const isLiveUser = profileCompletion !== null
  const score = isLiveUser
    ? Math.min(100, Math.max(0, Math.round(profileCompletion)))
    : 86

  const radius = 34
  const circumference = 2 * Math.PI * radius
  const strokeDashoffset = circumference - (score / 100) * circumference

  return (
    <div className="relative mx-auto w-full max-w-4xl">
      {/* Subtle outer glow */}
      <div
        aria-hidden
        className="from-indigo-500/20 via-violet-500/15 to-sky-500/20 pointer-events-none absolute -inset-2 -z-10 rounded-[28px] bg-gradient-to-r blur-2xl"
      />

      <div className="bg-card overflow-hidden rounded-2xl border border-border/90 shadow-[0_28px_80px_-32px_rgb(15_23_42/0.35)] dark:shadow-[0_28px_80px_-24px_rgb(0_0_0/0.75)]">
        {/* Browser chrome header */}
        <div className="bg-sand-50/90 flex flex-wrap items-center justify-between gap-3 border-b border-border/80 px-4 py-3">
          <div className="flex items-center gap-3">
            <div className="flex items-center gap-1.5" aria-hidden>
              <span className="size-2.5 rounded-full bg-rose-400/80" />
              <span className="size-2.5 rounded-full bg-amber-400/80" />
              <span className="size-2.5 rounded-full bg-emerald-400/80" />
            </div>
            <div className="bg-background/90 text-muted-foreground hidden items-center gap-1.5 rounded-md border border-border/70 px-2.5 py-0.5 text-xs font-medium sm:inline-flex">
              <ShieldCheckIcon weight="fill" className="text-success size-3.5" />
              passageai.app / workspace
            </div>
          </div>

          {/* Interactive preview switcher */}
          <div
            role="tablist"
            aria-label="Workspace preview modes"
            className="bg-muted/80 inline-flex rounded-xl p-1"
          >
            {tabs.map((tab) => {
              const active = activeTab === tab.id
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setActiveTab(tab.id)}
                  className={cn(
                    'inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-semibold transition-all duration-200',
                    active
                      ? 'bg-card text-foreground shadow-xs'
                      : 'text-muted-foreground hover:text-foreground',
                  )}
                >
                  <tab.icon
                    weight={active ? 'duotone' : 'regular'}
                    className={cn('size-3.5', active && 'text-brand-600')}
                  />
                  <span>{tab.label}</span>
                </button>
              )
            })}
          </div>
        </div>

        {/* Workspace body */}
        <div className="grid gap-6 p-5 sm:p-7 md:grid-cols-[200px_1fr]">
          {/* Mini sidebar preview */}
          <aside className="hidden flex-col justify-between border-r border-border/70 pr-5 md:flex">
            <div className="space-y-1">
              <p className="caption-4 text-muted-foreground mb-2 px-2 uppercase tracking-wider">
                Your Journey
              </p>
              {[
                { label: 'Readiness', icon: GaugeIcon, tab: 'readiness' as const },
                { label: 'AI Documents', icon: MagicWandIcon, tab: 'studio' as const },
                {
                  label: 'Scholarships',
                  icon: CurrencyCircleDollarIcon,
                  tab: 'funding' as const,
                },
                { label: 'Mock Interview', icon: MicrophoneIcon, tab: null },
                { label: 'Timeline', icon: CalendarCheckIcon, tab: null },
              ].map((item) => {
                const isSelected = item.tab === activeTab
                return (
                  <button
                    key={item.label}
                    type="button"
                    onClick={() => {
                      if (item.tab) {
                        setActiveTab(item.tab)
                      }
                    }}
                    className={cn(
                      'flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-left text-xs font-medium transition-colors',
                      isSelected
                        ? 'bg-brand-50 text-brand-700'
                        : 'text-muted-foreground hover:bg-muted/70 hover:text-foreground',
                    )}
                  >
                    <item.icon weight="duotone" className="size-4 shrink-0" />
                    {item.label}
                  </button>
                )
              })}
            </div>

            <div className="bg-sand-50 rounded-xl border border-border/70 p-3">
              <div className="flex items-center gap-2">
                <span className="bg-success size-2 rounded-full" />
                <span className="caption-4 text-foreground">
                  {isLiveUser ? 'Your live profile' : 'Interactive preview'}
                </span>
              </div>
              <p className="caption-5 text-muted-foreground mt-1">
                {isLiveUser
                  ? 'Synced with your saved profile.'
                  : 'Click tabs above to explore.'}
              </p>
            </div>
          </aside>

          {/* Active preview panel */}
          {activeTab === 'readiness' ? (
            <div className="space-y-5 text-left">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="flex items-center gap-4">
                  <div className="relative flex size-20 shrink-0 items-center justify-center">
                    <svg className="size-20 -rotate-90" viewBox="0 0 80 80">
                      <circle
                        cx="40"
                        cy="40"
                        r={radius}
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="6"
                        className="text-muted"
                      />
                      <circle
                        cx="40"
                        cy="40"
                        r={radius}
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="6"
                        strokeLinecap="round"
                        strokeDasharray={circumference}
                        strokeDashoffset={strokeDashoffset}
                        className="text-brand-600 transition-all duration-700 ease-out"
                      />
                    </svg>
                    <span className="title-2 text-foreground absolute font-bold tabular-nums">
                      {score}%
                    </span>
                  </div>
                  <div>
                    <p className="caption-3 text-brand-600">
                      {isLiveUser ? 'Live profile completion' : 'Application readiness'}
                    </p>
                    <h3 className="heading-6 text-foreground mt-0.5">
                      {score >= 80 ? 'Strong & submission ready' : 'Building momentum'}
                    </h3>
                    <p className="caption-2 text-muted-foreground mt-0.5">
                      Profile, documents, language tests and proof of funds scored together.
                    </p>
                  </div>
                </div>
                <Badge tone="success">
                  <CheckCircleIcon weight="fill" className="size-3.5" />
                  Low visa risk
                </Badge>
              </div>

              <div className="grid gap-3 sm:grid-cols-3">
                {[
                  {
                    icon: GraduationCapIcon,
                    title: 'Academic profile',
                    detail: 'BSc CS · GPA 3.82/4.0',
                    status: 'Verified',
                    tone: 'text-emerald-600 dark:text-emerald-400',
                  },
                  {
                    icon: TranslateIcon,
                    title: 'Language proof',
                    detail: 'IELTS 7.5 · Valid 2027',
                    status: 'Meets req',
                    tone: 'text-emerald-600 dark:text-emerald-400',
                  },
                  {
                    icon: CalendarCheckIcon,
                    title: 'Next milestone',
                    detail: 'Chevening Scholarship',
                    status: 'In 14 days',
                    tone: 'text-brand-600',
                  },
                ].map((item) => (
                  <div
                    key={item.title}
                    className="bg-sand-50/75 rounded-xl border border-border/70 p-3.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="bg-brand-50 text-brand-600 flex size-8 items-center justify-center rounded-lg">
                        <item.icon weight="duotone" className="size-4" />
                      </span>
                      <span className={cn('caption-4 font-semibold', item.tone)}>
                        {item.status}
                      </span>
                    </div>
                    <p className="body-5 text-foreground mt-3">{item.title}</p>
                    <p className="caption-5 text-muted-foreground mt-0.5 truncate">
                      {item.detail}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          ) : null}

          {activeTab === 'studio' ? (
            <div className="space-y-4 text-left">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="caption-3 text-brand-600">AI Document Studio</p>
                  <h3 className="heading-6 text-foreground">
                    Statement of Purpose · MSc Computer Science
                  </h3>
                </div>
                <div className="flex items-center gap-1.5">
                  <Badge tone="brand">
                    <SparkleIcon weight="fill" className="size-3" />
                    Version 3
                  </Badge>
                  <Badge tone="neutral">Grounded in profile</Badge>
                </div>
              </div>

              <div className="bg-sand-50/80 space-y-2.5 rounded-xl border border-border/70 p-4 text-sm leading-relaxed">
                <p className="text-foreground">
                  &ldquo;My undergraduate research in distributed systems and two years building
                  production backend services shaped my decision to pursue the MSc in Computer
                  Science at Technical University of Munich...&rdquo;
                </p>
                <p className="text-muted-foreground text-xs">
                  Auto-referenced: BSc Computer Science (3.82 GPA) · Software Engineer (2 yrs) ·
                  IELTS 7.5 · Zero invented claims.
                </p>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <FileTextIcon weight="duotone" className="text-brand-600 size-4" />
                  SOP, Cover Letter &amp; Motivation Letter with full version history
                </div>
                <span className="caption-3 text-success">Saved to private vault</span>
              </div>
            </div>
          ) : null}

          {activeTab === 'funding' ? (
            <div className="space-y-4 text-left">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="caption-3 text-brand-600">Scholarship &amp; Funding Match</p>
                  <h3 className="heading-6 text-foreground">
                    Compare awards side by side
                  </h3>
                </div>
                <Badge tone="brand">Open deadlines tracked</Badge>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                {[
                  {
                    name: 'DAAD EPOS Fellowship',
                    country: 'Germany · Master',
                    amount: '€934/mo + full tuition',
                    match: 92,
                    tag: 'Fully funded',
                  },
                  {
                    name: 'Chevening Scholarship',
                    country: 'United Kingdom · Master',
                    amount: 'Full tuition + living stipend',
                    match: 88,
                    tag: 'Closing soon',
                  },
                ].map((award) => (
                  <div
                    key={award.name}
                    className="bg-sand-50/75 space-y-2.5 rounded-xl border border-border/70 p-3.5"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="body-4 text-foreground">{award.name}</p>
                        <p className="caption-5 text-muted-foreground">{award.country}</p>
                      </div>
                      <Badge tone={award.tag === 'Fully funded' ? 'success' : 'brand'}>
                        {award.tag}
                      </Badge>
                    </div>
                    <p className="caption-2 text-foreground font-medium">{award.amount}</p>
                    <div className="space-y-1">
                      <div className="flex justify-between text-xs">
                        <span className="text-muted-foreground">Profile fit</span>
                        <span className="text-foreground font-semibold tabular-nums">
                          {award.match}%
                        </span>
                      </div>
                      <Progress value={award.match} className="h-1.5" />
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ) : null}
        </div>
      </div>
    </div>
  )
}
