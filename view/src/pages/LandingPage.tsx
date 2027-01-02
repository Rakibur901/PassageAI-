import {
  AirplaneTakeoffIcon,
  ArrowRightIcon,
  BriefcaseIcon,
  CalculatorIcon,
  CalendarCheckIcon,
  ChatCircleTextIcon,
  CheckCircleIcon,
  CompassIcon,
  CurrencyCircleDollarIcon,
  FileTextIcon,
  GlobeHemisphereWestIcon,
  GraduationCapIcon,
  HospitalIcon,
  LockKeyIcon,
  MagicWandIcon,
  MicrophoneIcon,
  PlusIcon,
  ShieldCheckIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { HeroPreview } from '@/components/marketing/hero-preview'
import { Reveal } from '@/components/marketing/reveal'
import { SiteFooter } from '@/components/marketing/site-footer'
import { SiteHeader } from '@/components/marketing/site-header'
import { TaglineReveal } from '@/components/marketing/tagline-reveal'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/hooks/useAuth'

const highlights = [
  {
    value: '18+',
    label: 'Integrated planning tools',
    detail: 'From university discovery to arrival checklists',
  },
  {
    value: 'AI',
    label: 'Grounded writing & interview coach',
    detail: 'Uses only your real profile facts, never fluff',
  },
  {
    value: '100%',
    label: 'Free for every student',
    detail: 'Browse catalogs openly or save a private workspace',
  },
  {
    value: 'Private',
    label: 'Student-owned records',
    detail: 'Role-protected documents and encrypted sessions',
  },
]

const journeySteps = [
  {
    step: '01',
    title: 'Discover & compare',
    description:
      'Search universities, scholarships, career demand, and nearby hospitals across destinations — compare up to four side by side.',
    icon: GlobeHemisphereWestIcon,
  },
  {
    step: '02',
    title: 'Build one master profile',
    description:
      'Add your degrees, GPA, work history, and IELTS/TOEFL scores once. Every eligibility check, timeline, and AI draft reuses it.',
    icon: MagicWandIcon,
  },
  {
    step: '03',
    title: 'Verify funds & visa readiness',
    description:
      'Model tuition and living costs, verify proof of funds against visa minimums, catch missing documents, and review risk flags.',
    icon: ShieldCheckIcon,
  },
  {
    step: '04',
    title: 'Rehearse & fly prepared',
    description:
      'Practise realistic AI visa interviews with scored feedback, book embassy slots, and check off departure and arrival essentials.',
    icon: AirplaneTakeoffIcon,
  },
]

const publicCatalogs = [
  {
    to: '/universities',
    icon: GraduationCapIcon,
    title: 'Universities',
    description: 'Filter global programs by country, degree level, tuition, and intake.',
    accent: 'bg-indigo-500/10 text-indigo-600 dark:text-indigo-400',
  },
  {
    to: '/scholarships',
    icon: CurrencyCircleDollarIcon,
    title: 'Scholarships',
    description: 'Track open funding awards, eligibility criteria, and closing deadlines.',
    accent: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/careers',
    icon: BriefcaseIcon,
    title: 'Career Outlook',
    description: 'Compare target occupations, global demand, salaries, and required skills.',
    accent: 'bg-sky-500/10 text-sky-600 dark:text-sky-400',
  },
  {
    to: '/hospitals',
    icon: HospitalIcon,
    title: 'Student Healthcare',
    description: 'Explore hospitals and medical departments near your target universities.',
    accent: 'bg-rose-500/10 text-rose-600 dark:text-rose-400',
  },
]

const promises = [
  {
    icon: LockKeyIcon,
    title: 'Zero-upload ID privacy',
    description: 'Passports, NIDs, photos, and bank files are checked locally in your browser—never uploaded to our servers.',
  },
  {
    icon: SparkleIcon,
    title: 'Transparent AI',
    description: 'Every generated draft builds strictly on facts you enter—never fabricated.',
  },
  {
    icon: CompassIcon,
    title: 'Explainable scores',
    description: 'Readiness scores and visa risk checks show the exact rule behind every flag.',
  },
]

const faqs = [
  {
    question: 'Is PassageAI free to use?',
    answer:
      'Yes. You can browse universities, scholarships, careers, and hospitals without an account, and create a free student workspace to track applications, store documents, and use AI tools.',
  },
  {
    question: 'Does the AI invent details in my Statement of Purpose?',
    answer:
      'No. The document studio drafts exclusively from the education, experience, language tests, and target program details in your profile, keeping every version editable in your own voice.',
  },
  {
    question: 'How does the visa readiness and risk check work?',
    answer:
      'PassageAI combines your profile completeness, verified documents, language scores, and proof-of-funds gap into a transparent 0–100 readiness score with clear action items.',
  },
  {
    question: 'Who can see my uploaded documents and profile?',
    answer:
      'Only your own authenticated account. Uploaded files are stored privately and never shared with other applicants.',
  },
  {
    question: 'Can I use PassageAI on mobile?',
    answer:
      'Yes. Every catalog, checklist, AI studio, and dashboard view adapts smoothly from phone screens to wide desktops, in both light and dark themes.',
  },
]

export function LandingPage() {
  const { isAuthenticated } = useAuth()
  const [profileCompletion, setProfileCompletion] = useState<number | null>(null)

  useEffect(() => {
    if (!isAuthenticated) {
      setProfileCompletion(null)
      return
    }

    let active = true
    getMyProfile()
      .then((profile) => {
        if (active) {
          setProfileCompletion(profile.completionPercent)
        }
      })
      .catch(() => {
        if (active) {
          setProfileCompletion(null)
        }
      })

    return () => {
      active = false
    }
  }, [isAuthenticated])

  return (
    <main id="top" className="bg-background relative overflow-x-clip">
      <a
        href="#main-content"
        className="focus:bg-primary focus:text-primary-foreground sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:rounded-lg focus:px-4 focus:py-2 focus:text-sm focus:font-semibold"
      >
        Skip to content
      </a>

      <SiteHeader />

      {/* Hero with subtle architectural grid + ambient radial mesh */}
      <section id="main-content" className="hero-mesh relative pt-20 pb-20 sm:pt-24 sm:pb-28">
        <div
          aria-hidden
          className="bg-grid-pattern pointer-events-none absolute inset-0 -z-10 [mask-image:radial-gradient(ellipse_75%_65%_at_50%_20%,black,transparent)]"
        />

        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <div className="mx-auto flex max-w-4xl flex-col items-center text-center">
            <Badge tone="brand" size="md" className="shadow-xs">
              <SparkleIcon weight="fill" className="size-3.5" />
              AI-powered study abroad &amp; visa workspace
            </Badge>

            <h1 className="heading-1 mt-6 text-balance">
              Plan your entire study-abroad journey,{' '}
              <span className="text-gradient-hero">in one intelligent workspace.</span>
            </h1>

            <p className="body-3 text-muted-foreground mt-6 max-w-2xl text-pretty sm:text-lg">
              Compare global universities and scholarships, draft tailored SOPs with AI,
              check visa readiness and proof of funds, and rehearse your embassy interview—all
              from a single student profile.
            </p>

            <div className="mt-8 flex w-full flex-col justify-center gap-3 sm:w-auto sm:flex-row">
              <Button size="lg" asChild className="shadow-md shadow-indigo-600/20">
                <Link to={isAuthenticated ? '/dashboard' : '/register'}>
                  {isAuthenticated ? 'Open my workspace' : 'Start free workspace'}
                  <ArrowRightIcon className="size-4" />
                </Link>
              </Button>
              <Button size="lg" variant="outline" asChild>
                <Link to="/universities">
                  <GlobeHemisphereWestIcon weight="duotone" className="size-4.5" />
                  Explore universities
                </Link>
              </Button>
            </div>

            <div className="caption-2 text-muted-foreground mt-6 flex flex-wrap items-center justify-center gap-x-5 gap-y-2">
              <span className="inline-flex items-center gap-1.5">
                <CheckCircleIcon weight="fill" className="text-success size-4" />
                No credit card required
              </span>
              <span className="inline-flex items-center gap-1.5">
                <CheckCircleIcon weight="fill" className="text-success size-4" />
                Browse catalogs without signing up
              </span>
              <span className="inline-flex items-center gap-1.5">
                <CheckCircleIcon weight="fill" className="text-success size-4" />
                Private &amp; student-owned data
              </span>
            </div>
          </div>

          {/* Interactive product workspace preview */}
          <div className="mt-14 sm:mt-16">
            <HeroPreview profileCompletion={profileCompletion} />
          </div>
        </div>
      </section>

      {/* Highlights strip */}
      <section className="border-border/70 bg-sand-50/70 border-y">
        <div className="mx-auto grid max-w-6xl gap-6 px-4 py-10 sm:grid-cols-2 sm:px-6 lg:grid-cols-4">
          {highlights.map((item) => (
            <div key={item.label} className="space-y-1">
              <p className="heading-5 text-brand-600">{item.value}</p>
              <p className="title-4 text-foreground">{item.label}</p>
              <p className="caption-5 text-muted-foreground">{item.detail}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Tagline reveal */}
      <section className="border-border/70 border-b">
        <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
          <TaglineReveal
            className="heading-3 max-w-4xl"
            text="Applying abroad is not one task. It is a hundred small decisions that all have to agree with each other."
          />
        </div>
      </section>

      {/* 4-Stage Student Journey */}
      <section id="how-it-works" className="border-border/70 border-b">
        <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
          <Reveal className="max-w-2xl">
            <p className="caption-3 text-brand-600 uppercase tracking-wider">How It Works</p>
            <h2 className="heading-3 mt-2 text-balance">
              Four clear stages, from first search to landing abroad.
            </h2>
          </Reveal>

          <ol className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {journeySteps.map((step, index) => (
              <Reveal key={step.step} delay={index * 70}>
                <li className="bg-card relative flex h-full flex-col rounded-2xl border border-border/80 p-6">
                  <div className="flex items-center justify-between">
                    <span className="bg-brand-50 text-brand-700 title-4 rounded-lg px-2.5 py-1 font-bold tabular-nums">
                      {step.step}
                    </span>
                    <step.icon weight="duotone" className="text-brand-600 size-6" />
                  </div>
                  <h3 className="title-2 mt-5">{step.title}</h3>
                  <p className="body-6 text-muted-foreground mt-2">{step.description}</p>
                </li>
              </Reveal>
            ))}
          </ol>
        </div>
      </section>

      {/* Bento Feature Showcase */}
      <section id="features" className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
        <Reveal className="max-w-2xl">
          <p className="caption-3 text-brand-600 uppercase tracking-wider">Platform Capabilities</p>
          <h2 className="heading-3 mt-2 text-balance">
            Everything scattered across spreadsheets, now connected.
          </h2>
          <p className="body-3 text-muted-foreground mt-4">
            Every module reads from your single student profile so deadlines, financial estimates,
            documents, and interview preparation stay automatically in sync.
          </p>
        </Reveal>

        <div className="mt-12 grid gap-5 md:grid-cols-6">
          {/* Featured wide card 1: AI Studio */}
          <Reveal className="md:col-span-4">
            <article className="card-interactive flex h-full flex-col justify-between p-6 sm:p-7">
              <div>
                <div className="flex items-center justify-between gap-3">
                  <span className="flex size-11 items-center justify-center rounded-xl bg-indigo-500/10 text-indigo-600 dark:text-indigo-400">
                    <MagicWandIcon weight="duotone" className="size-6" />
                  </span>
                  <Badge tone="brand">AI-Powered</Badge>
                </div>
                <h3 className="title-1 mt-5">AI Document Studio &amp; Version Vault</h3>
                <p className="body-6 text-muted-foreground mt-2 max-w-xl">
                  Generate tailored Statements of Purpose, cover letters, and motivation letters
                  grounded in your academic record, work history, and target program—with full
                  versioning and manual editing.
                </p>
              </div>
              <div className="bg-sand-50/90 mt-6 flex flex-wrap items-center gap-2 rounded-xl border border-border/70 p-3 text-xs">
                <span className="bg-card rounded-md border border-border/80 px-2.5 py-1 font-medium">
                  SOP Draft v3
                </span>
                <span className="bg-card rounded-md border border-border/80 px-2.5 py-1 font-medium">
                  Cover Letter
                </span>
                <span className="bg-card rounded-md border border-border/80 px-2.5 py-1 font-medium">
                  Motivation Letter
                </span>
                <span className="text-success ml-auto font-semibold">Grounded in your facts</span>
              </div>
            </article>
          </Reveal>

          {/* Card 2: Mock Interview */}
          <Reveal delay={60} className="md:col-span-2">
            <article className="card-interactive flex h-full flex-col justify-between p-6">
              <div>
                <div className="flex items-center justify-between gap-2">
                  <span className="flex size-11 items-center justify-center rounded-xl bg-violet-500/10 text-violet-600 dark:text-violet-400">
                    <MicrophoneIcon weight="duotone" className="size-6" />
                  </span>
                  <Badge tone="brand">AI Coach</Badge>
                </div>
                <h3 className="title-1 mt-5">Mock Visa Interviews</h3>
                <p className="body-6 text-muted-foreground mt-2">
                  Rehearse embassy questions tailored to your exact application and risk flags, then
                  review structured feedback and scores.
                </p>
              </div>
              <p className="caption-4 text-brand-600 mt-5">Real-time Q&amp;A + score breakdown</p>
            </article>
          </Reveal>

          {/* Card 3: Financial & Proof of Funds */}
          <Reveal delay={90} className="md:col-span-2">
            <article className="card-interactive flex h-full flex-col justify-between p-6">
              <div>
                <span className="flex size-11 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-600 dark:text-emerald-400">
                  <CalculatorIcon weight="duotone" className="size-6" />
                </span>
                <h3 className="title-1 mt-5">Financial Plan &amp; Proof of Funds</h3>
                <p className="body-6 text-muted-foreground mt-2">
                  Estimate tuition, living, and relocation costs per application and test your
                  funding against visa thresholds.
                </p>
              </div>
              <p className="caption-4 text-emerald-600 dark:text-emerald-400 mt-5">
                Instant funding gap detection
              </p>
            </article>
          </Reveal>

          {/* Featured wide card 4: Visa Readiness & Timeline */}
          <Reveal delay={120} className="md:col-span-4">
            <article className="card-interactive flex h-full flex-col justify-between p-6 sm:p-7">
              <div>
                <div className="flex items-center justify-between gap-3">
                  <span className="flex size-11 items-center justify-center rounded-xl bg-sky-500/10 text-sky-600 dark:text-sky-400">
                    <ShieldCheckIcon weight="duotone" className="size-6" />
                  </span>
                  <Badge tone="success">Rule-based &amp; transparent</Badge>
                </div>
                <h3 className="title-1 mt-5">Readiness Scoring, Visa Risk &amp; Smart Timelines</h3>
                <p className="body-6 text-muted-foreground mt-2 max-w-xl">
                  See a live 0–100 readiness score across profile, documents, tests, and funds.
                  Catch submission blockers early, schedule embassy appointments, and stay ahead of
                  every deadline with automated reminders.
                </p>
              </div>
              <div className="mt-6 grid grid-cols-3 gap-2.5 text-center">
                {[
                  { label: 'Document Check', icon: FileTextIcon },
                  { label: 'Visa Risk Engine', icon: ShieldCheckIcon },
                  { label: 'Deadlines & Slots', icon: CalendarCheckIcon },
                ].map((chip) => (
                  <div
                    key={chip.label}
                    className="bg-sand-50/90 flex items-center justify-center gap-1.5 rounded-xl border border-border/70 px-2.5 py-2 text-xs font-medium"
                  >
                    <chip.icon weight="duotone" className="text-brand-600 size-4 shrink-0" />
                    <span className="truncate">{chip.label}</span>
                  </div>
                ))}
              </div>
            </article>
          </Reveal>
        </div>
      </section>

      {/* Explore public catalogs without signing in */}
      <section className="border-border/70 bg-sand-50/70 border-y">
        <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <Reveal className="max-w-2xl">
              <p className="caption-3 text-brand-600 uppercase tracking-wider">Open Catalogs</p>
              <h2 className="heading-3 mt-2 text-balance">
                Start researching right now—no account needed.
              </h2>
              <p className="body-3 text-muted-foreground mt-3">
                Explore live university programs, scholarships, career outlooks, and local
                hospitals before creating your workspace.
              </p>
            </Reveal>
          </div>

          <div className="mt-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {publicCatalogs.map((catalog, index) => (
              <Reveal key={catalog.to} delay={index * 60}>
                <Link
                  to={catalog.to}
                  className="card-interactive group flex h-full flex-col justify-between p-5"
                >
                  <div>
                    <span
                      className={`flex size-11 items-center justify-center rounded-xl ${catalog.accent}`}
                    >
                      <catalog.icon weight="duotone" className="size-6" />
                    </span>
                    <h3 className="title-2 mt-4 flex items-center gap-1.5">
                      {catalog.title}
                      <ArrowRightIcon className="text-muted-foreground size-4 transition-transform duration-200 group-hover:translate-x-1" />
                    </h3>
                    <p className="body-6 text-muted-foreground mt-1.5">{catalog.description}</p>
                  </div>
                  <p className="caption-3 text-brand-600 mt-4">Browse catalog</p>
                </Link>
              </Reveal>
            ))}
          </div>
        </div>
      </section>

      {/* Trust & Principles */}
      <section className="border-border/70 border-t">
        <div className="mx-auto grid max-w-6xl gap-6 px-4 py-16 sm:grid-cols-3 sm:px-6">
          {promises.map((promise) => (
            <Reveal key={promise.title}>
              <div className="bg-card flex items-start gap-3.5 rounded-2xl border border-border/70 p-5">
                <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
                  <promise.icon weight="duotone" className="size-5" />
                </span>
                <div>
                  <h3 className="title-3">{promise.title}</h3>
                  <p className="body-6 text-muted-foreground mt-1">{promise.description}</p>
                </div>
              </div>
            </Reveal>
          ))}
        </div>
      </section>

      {/* FAQ */}
      <section id="faq" className="border-border/70 border-t">
        <div className="mx-auto grid max-w-6xl gap-10 px-4 py-20 sm:px-6 sm:py-24 lg:grid-cols-[0.8fr_1.2fr]">
          <Reveal>
            <p className="caption-3 text-brand-600 uppercase tracking-wider">Questions</p>
            <h2 className="heading-3 mt-2 text-balance">
              Straight answers before you start.
            </h2>
            <p className="body-3 text-muted-foreground mt-4">
              Everything is designed to stay clear, private, and genuinely useful for
              international applicants.
            </p>
          </Reveal>

          <div className="divide-border/70 divide-y">
            {faqs.map((faq) => (
              <details key={faq.question} className="group py-5">
                <summary className="flex cursor-pointer list-none items-center justify-between gap-4 [&::-webkit-details-marker]:hidden">
                  <span className="title-3">{faq.question}</span>
                  <PlusIcon
                    aria-hidden
                    className="text-muted-foreground size-5 shrink-0 transition-transform duration-300 ease-brand group-open:rotate-45"
                  />
                </summary>
                <p className="body-6 text-muted-foreground mt-3 max-w-prose">
                  {faq.answer}
                </p>
              </details>
            ))}
          </div>
        </div>
      </section>

      {/* Final call to action */}
      <section className="mx-auto max-w-6xl px-4 pb-20 sm:px-6 sm:pb-24">
        <Reveal>
          <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-indigo-700 via-brand-600 to-slate-900 px-6 py-16 text-center text-white shadow-2xl shadow-indigo-950/25 sm:px-12">
            <div
              aria-hidden
              className="pointer-events-none absolute inset-0 opacity-20 [background-image:linear-gradient(to_right,white_1px,transparent_1px),linear-gradient(to_bottom,white_1px,transparent_1px)] [background-size:36px_36px]"
            />
            <div className="relative mx-auto max-w-2xl">
              <Badge className="border-white/20 bg-white/15 text-white ring-0">
                <ChatCircleTextIcon weight="fill" className="size-3.5" />
                Ready when you are
              </Badge>
              <h2 className="heading-3 mt-5 text-balance text-white">
                Build your profile once. Unlock every study-abroad step.
              </h2>
              <p className="mx-auto mt-3 max-w-xl text-base text-white/80">
                Create your free workspace in under a minute and keep your applications, funding,
                documents, and visa prep organized in one place.
              </p>
              <div className="mt-8 flex flex-col justify-center gap-3 sm:flex-row">
                <Button
                  size="lg"
                  asChild
                  className="bg-white text-indigo-700 hover:bg-indigo-50"
                >
                  <Link to={isAuthenticated ? '/dashboard' : '/register'}>
                    {isAuthenticated ? 'Open dashboard' : 'Create free account'}
                    <ArrowRightIcon className="size-4" />
                  </Link>
                </Button>
                <Button
                  size="lg"
                  variant="outline"
                  asChild
                  className="border-white/30 bg-white/5 text-white hover:bg-white/15 hover:text-white"
                >
                  <Link to="/scholarships">Explore scholarships</Link>
                </Button>
              </div>
            </div>
          </div>
        </Reveal>
      </section>

      <SiteFooter />
    </main>
  )
}
