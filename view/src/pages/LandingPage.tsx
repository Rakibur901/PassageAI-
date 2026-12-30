import {
  ArrowRightIcon,
  CalendarCheckIcon,
  ChatCircleTextIcon,
  CheckIcon,
  CompassIcon,
  FileTextIcon,
  LockKeyIcon,
  MicrophoneIcon,
  PlusIcon,
  SparkleIcon,
  UserCircleIcon,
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

const features = [
  {
    icon: UserCircleIcon,
    title: 'One profile, reused everywhere',
    description:
      'Enter education, work and language tests once, then draw on them in every application.',
  },
  {
    icon: FileTextIcon,
    title: 'Documents in your voice',
    description:
      'Draft statements and cover letters from your own details, then edit until it sounds like you.',
  },
  {
    icon: CalendarCheckIcon,
    title: 'Deadlines you will not miss',
    description:
      'Keep scholarships, tests and submission dates on one timeline with reminders ahead of time.',
  },
  {
    icon: MicrophoneIcon,
    title: 'Practise the visa interview',
    description:
      'Rehearse likely questions and get structured feedback before the real conversation.',
  },
]

const steps = [
  {
    title: 'Build your profile',
    description:
      'Add education, work and language tests. The page shows exactly what is still missing.',
  },
  {
    title: 'Shortlist and apply',
    description:
      'Compare universities and scholarships, then track each application as you submit it.',
  },
  {
    title: 'Write and practise',
    description:
      'Generate drafts from your profile, refine them, and rehearse for the interview.',
  },
]

const promises = [
  {
    icon: LockKeyIcon,
    title: 'Private by default',
    description: 'Only you can read or change your own records.',
  },
  {
    icon: SparkleIcon,
    title: 'Yours to edit',
    description: 'Every draft is a starting point, never a final answer.',
  },
  {
    icon: CompassIcon,
    title: 'Nothing hidden',
    description: 'Scores and completion are calculated from your own data.',
  },
]

const faqs = [
  {
    question: 'Is Passage AI free to use?',
    answer:
      'Yes. It is a course project for CSE470 at BRAC University, so there is no paid plan.',
  },
  {
    question: 'Does it write my application for me?',
    answer:
      'It drafts from the details you provide. You review and rewrite, so the final text stays yours.',
  },
  {
    question: 'Who can see my profile?',
    answer:
      'Only you. Applicants can read and change their own records and nothing else.',
  },
  {
    question: 'What can I keep in one place?',
    answer:
      'Your profile, education, work experience, language tests, documents, deadlines, funding notes and interview practice.',
  },
  {
    question: 'Does it work on my phone?',
    answer:
      'Yes. Every page is built to stay readable and usable from a small screen upward.',
  },
  {
    question: 'What happens to my data?',
    answer:
      'It stays in your account. AI features only receive the details a task needs, and nothing more.',
  },
]

export function LandingPage() {
  const { isAuthenticated } = useAuth()
  const [profileCompletion, setProfileCompletion] = useState<number | null>(null)

  /**
   * The hero only shows a completion percentage to a signed-in visitor, and
   * only the real one. The public page never fetches the profile.
   */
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
    <main id="top" className="bg-background">
      <a
        href="#main-content"
        className="focus:bg-primary focus:text-primary-foreground sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:rounded-lg focus:px-4 focus:py-2 focus:text-sm focus:font-semibold"
      >
        Skip to content
      </a>

      <SiteHeader />

      {/* Hero */}
      <section
        id="main-content"
        className="mx-auto max-w-6xl px-4 pt-28 pb-20 sm:px-6 sm:pt-32 sm:pb-24"
      >
        <div className="mx-auto flex max-w-4xl flex-col items-center text-center">
          <Badge tone="brand" size="md">
            <SparkleIcon weight="fill" className="size-3.5" />
            Application workspace
          </Badge>

          <h1 className="heading-1 mt-6 text-balance">
            Every step to studying abroad,{' '}
            <span className="text-gradient-hero">
              in one calm workspace.
            </span>
          </h1>

          <p className="body-3 text-muted-foreground mt-6 max-w-2xl text-pretty">
            Passage AI keeps your profile, documents, deadlines, funding notes
            and interview practice together, and helps you write each
            application in your own voice.
          </p>

          <div className="mt-8 flex w-full flex-col justify-center gap-3 sm:w-auto sm:flex-row">
            <Button size="lg" asChild>
              <Link to={isAuthenticated ? '/dashboard' : '/register'}>
                {isAuthenticated ? 'Open dashboard' : 'Create your account'}
                <ArrowRightIcon className="size-4" />
              </Link>
            </Button>
            <Button size="lg" variant="outline" asChild>
              <Link to={isAuthenticated ? '/profile' : '/universities'}>
                {isAuthenticated ? 'Go to profile' : 'Explore universities'}
              </Link>
            </Button>
          </div>

          <div className="caption-2 text-muted-foreground mt-5 flex flex-wrap items-center justify-center gap-x-4 gap-y-1.5">
            <span>Browse without signing in:</span>
            <Link
              to="/universities"
              className="text-foreground hover:text-brand-600 underline underline-offset-4 transition-colors"
            >
              Universities
            </Link>
            <Link
              to="/scholarships"
              className="text-foreground hover:text-brand-600 underline underline-offset-4 transition-colors"
            >
              Scholarships
            </Link>
            <Link
              to="/careers"
              className="text-foreground hover:text-brand-600 underline underline-offset-4 transition-colors"
            >
              Careers
            </Link>
            <Link
              to="/hospitals"
              className="text-foreground hover:text-brand-600 underline underline-offset-4 transition-colors"
            >
              Hospitals
            </Link>
          </div>
        </div>

        {isAuthenticated && profileCompletion !== null ? (
          <div className="mt-16 sm:mt-20">
            <HeroPreview profileCompletion={profileCompletion} />
          </div>
        ) : null}
      </section>

      {/* Tagline reveal */}
      <section className="border-border/70 border-y">
        <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
          <TaglineReveal
            className="heading-3 max-w-4xl"
            text="Applying abroad is not one task. It is a hundred small ones that all have to agree with each other."
          />
        </div>
      </section>

      {/* Features */}
      <section id="features" className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
        <Reveal className="max-w-2xl">
          <p className="caption-3 text-brand-600">What you get</p>
          <h2 className="heading-4 mt-3 text-balance">
            The whole application, not a folder of loose files.
          </h2>
          <p className="body-3 text-muted-foreground mt-4 max-w-[680px]">
            Four pieces of the process that usually live in different places,
            kept together so nothing contradicts anything else.
          </p>
        </Reveal>

        <div className="mt-12 grid gap-6 sm:grid-cols-2">
          {features.map((feature, index) => (
            <Reveal key={feature.title} delay={index * 70}>
              <article className="bg-card group h-full rounded-xl border border-border/80 p-6 transition-colors duration-300 ease-brand hover:border-brand-200">
                <span className="bg-brand-50 text-brand-600 flex size-11 items-center justify-center rounded-xl transition-transform duration-300 ease-brand group-hover:-rotate-6">
                  <feature.icon weight="duotone" className="size-6" />
                </span>
                <h3 className="title-1 mt-5">{feature.title}</h3>
                <p className="body-6 text-muted-foreground mt-2">
                  {feature.description}
                </p>
              </article>
            </Reveal>
          ))}
        </div>
      </section>

      {/* How it works */}
      <section
        id="how-it-works"
        className="bg-sand-50 border-border/70 border-y"
      >
        <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
          <Reveal className="max-w-2xl">
            <p className="caption-3 text-brand-600">How it works</p>
            <h2 className="heading-4 mt-3 text-balance">
              Three steps, in the order you actually do them.
            </h2>
          </Reveal>

          <ol className="mt-12 grid gap-8 sm:grid-cols-3">
            {steps.map((step, index) => (
              <Reveal key={step.title} delay={index * 80}>
                <li className="relative">
                  <span className="bg-primary text-primary-foreground title-3 flex size-10 items-center justify-center rounded-full tabular-nums">
                    {index + 1}
                  </span>
                  <h3 className="title-1 mt-5">{step.title}</h3>
                  <p className="body-6 text-muted-foreground mt-2">
                    {step.description}
                  </p>
                </li>
              </Reveal>
            ))}
          </ol>
        </div>
      </section>

      {/* Promises */}
      <section className="mx-auto max-w-6xl px-4 py-20 sm:px-6 sm:py-24">
        <div className="grid gap-6 sm:grid-cols-3">
          {promises.map((promise) => (
            <Reveal key={promise.title}>
              <div className="flex items-start gap-3">
                <span className="text-brand-600 mt-0.5">
                  <promise.icon weight="duotone" className="size-6" />
                </span>
                <div>
                  <h3 className="title-3">{promise.title}</h3>
                  <p className="body-6 text-muted-foreground mt-1">
                    {promise.description}
                  </p>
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
            <p className="caption-3 text-brand-600">Questions</p>
            <h2 className="heading-4 mt-3 text-balance">
              Straight answers before you start.
            </h2>
            <p className="body-3 text-muted-foreground mt-4">
              Something still unclear? The product is small enough that the
              answer is usually one page away.
            </p>
          </Reveal>

          <div className="divide-border/70 divide-y">
            {faqs.map((faq) => (
              <details key={faq.question} className="group py-5">
                <summary className="flex cursor-pointer list-none items-center justify-between gap-4 [&::-webkit-details-marker]:hidden">
                  <span className="title-3">{faq.question}</span>
                  <PlusIcon
                    aria-hidden
                    className="text-muted-foreground shrink-0 size-5 transition-transform duration-300 ease-brand group-open:rotate-45"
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
          <div className="bg-primary text-primary-foreground rounded-2xl px-6 py-14 text-center sm:px-12">
            <Badge className="border-white/20 bg-white/10 text-white">
              <ChatCircleTextIcon weight="fill" className="size-3.5" />
              Start here
            </Badge>
            <h2 className="heading-4 mt-5 text-balance">
              Start with your profile. Everything else builds on it.
            </h2>
            <p className="text-primary-foreground/80 mx-auto mt-3 max-w-xl text-base">
              It takes a few minutes, and it makes every later step faster.
            </p>
            <div className="mt-8 flex flex-col justify-center gap-3 sm:flex-row">
              <Button
                size="lg"
                asChild
                className="bg-white text-brand-700 hover:bg-white/90"
              >
                <Link to={isAuthenticated ? '/profile' : '/register'}>
                  {isAuthenticated ? 'Go to profile' : 'Create your account'}
                  <ArrowRightIcon className="size-4" />
                </Link>
              </Button>
              <Button
                size="lg"
                variant="outline"
                asChild
                className="border-white/30 bg-transparent text-white hover:bg-white/10 hover:text-white"
              >
                <Link to="/login">
                  <CheckIcon className="size-4" />
                  I already have an account
                </Link>
              </Button>
            </div>
          </div>
        </Reveal>
      </section>

      <SiteFooter />
    </main>
  )
}
