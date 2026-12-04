import { ArrowLeftIcon } from '@phosphor-icons/react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { SiteFooter } from '@/components/marketing/site-footer'
import { Button } from '@/components/ui/button'

interface LegalSection {
  heading: string
  body: ReactNode
}

interface LegalPageProps {
  title: string
  updated: string
  intro: string
  sections: LegalSection[]
}

function LegalPage({ title, updated, intro, sections }: LegalPageProps) {
  return (
    <main className="bg-background min-h-svh">
      <div className="border-border/70 border-b">
        <div className="mx-auto flex h-16 max-w-3xl items-center justify-between px-4 sm:px-6">
          <Logo />
          <Button variant="ghost" size="sm" asChild>
            <Link to="/">
              <ArrowLeftIcon className="size-4" />
              Back to home
            </Link>
          </Button>
        </div>
      </div>

      <article className="mx-auto max-w-3xl px-4 py-16 sm:px-6">
        <p className="caption-3 text-brand-600">{updated}</p>
        <h1 className="heading-3 mt-3">{title}</h1>
        <p className="body-3 text-muted-foreground mt-4">{intro}</p>

        <div className="mt-10 space-y-8">
          {sections.map((section) => (
            <section key={section.heading} className="space-y-2">
              <h2 className="title-1">{section.heading}</h2>
              <div className="body-6 text-muted-foreground space-y-2">
                {section.body}
              </div>
            </section>
          ))}
        </div>
      </article>

      <SiteFooter />
    </main>
  )
}

export function PrivacyPage() {
  return (
    <LegalPage
      title="Privacy"
      updated="Last updated December 2026"
      intro="A plain description of what Passage AI stores, who can see it, and what leaves the app."
      sections={[
        {
          heading: 'What we store',
          body: (
            <>
              <p>
                Your email address, a hashed password, and the profile details
                you choose to enter: education, work experience, language tests
                and your application goals.
              </p>
              <p>Passwords are stored as hashes and never in plain text.</p>
            </>
          ),
        },
        {
          heading: 'Who can see it',
          body: (
            <p>
              Only you. Applicants can read and change their own records, and
              every request is checked against the signed in account.
            </p>
          ),
        },
        {
          heading: 'AI features',
          body: (
            <p>
              When you use a writing or interview feature, only the details that
              task needs are sent to the AI service. Full profiles are never
              forwarded.
            </p>
          ),
        },
        {
          heading: 'Deleting your data',
          body: (
            <p>
              Removing your account removes your profile and every record that
              belongs to it.
            </p>
          ),
        },
      ]}
    />
  )
}

export function TermsPage() {
  return (
    <LegalPage
      title="Terms"
      updated="Last updated December 2026"
      intro="The short version of what this project is and what it does not promise."
      sections={[
        {
          heading: 'A course project',
          body: (
            <p>
              Passage AI is built for CSE470 at BRAC University. It is provided
              as is, for learning and demonstration, without any paid plan.
            </p>
          ),
        },
        {
          heading: 'Your account',
          body: (
            <p>
              Keep your password to yourself. You are responsible for the
              activity that happens under your account.
            </p>
          ),
        },
        {
          heading: 'What it does not promise',
          body: (
            <p>
              The app helps you plan and write. It cannot guarantee admission,
              scholarships or a visa, and nothing it produces should be treated
              as legal or immigration advice.
            </p>
          ),
        },
        {
          heading: 'Reasonable use',
          body: (
            <p>
              Do not use the service to store other people&apos;s personal data
              or to submit false information to a university.
            </p>
          ),
        },
      ]}
    />
  )
}
