import { ArrowLeftIcon } from '@phosphor-icons/react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { Logo } from '@/components/brand/logo'
import { SiteFooter } from '@/components/marketing/site-footer'
import { Button } from '@/components/ui/button'
import { ThemeToggle } from '@/components/ui/theme-toggle'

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
      <div className="border-border/80 border-b">
        <div className="mx-auto flex h-16 max-w-3xl items-center justify-between px-4 sm:px-6">
          <Logo />
          <div className="flex items-center gap-2">
            <ThemeToggle />
            <Button variant="ghost" size="sm" asChild>
              <Link to="/">
                <ArrowLeftIcon className="size-4" />
                Back to home
              </Link>
            </Button>
          </div>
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
              <div className="body-6 text-muted-foreground space-y-2 leading-relaxed">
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
      title="Privacy Policy"
      updated="Last updated December 2026"
      intro="A clear overview of what PassageAI collects, how your data is protected, and the controls you have over your records."
      sections={[
        {
          heading: 'What we store',
          body: (
            <>
              <p>
                We store only the information you choose to save in your workspace: your
                email address, a salted BCrypt password hash, your applicant profile
                (education, work experience, language scores, and study goals), tracked
                applications, reminders, and uploaded documents.
              </p>
              <p>
                Passwords and password-reset tokens are never stored in plain text. Reset
                tokens are hashed with SHA-256, expire after 60 minutes, and work only once.
              </p>
            </>
          ),
        },
        {
          heading: 'Access control & session security',
          body: (
            <p>
              Every private API request is authenticated and strictly scoped to the signed-in
              account so no student can view or modify another student&apos;s profile,
              documents, or applications. Changing or resetting your password immediately
              revokes all previously issued sessions.
            </p>
          ),
        },
        {
          heading: 'Zero-upload document privacy',
          body: (
            <p>
              Sensitive personal documents—such as passports, NIDs, photos, transcripts,
              and bank statements—are inspected locally inside your browser (magic-byte
              format, size, resolution, and SHA-256 fingerprint) and never uploaded to
              PassageAI&apos;s servers. Only checklist metadata, expiry dates, and any
              personal cloud bookmark link you choose to add are saved to your account.
            </p>
          ),
        },
        {
          heading: 'AI data minimization',
          body: (
            <p>
              When you use AI document drafting or mock visa interviews, only the specific
              fields required for that prompt are sent over an authenticated internal
              channel. Your credentials, unrelated files, and raw uploads are never sent to
              AI providers, and personal payloads are never written to server logs.
            </p>
          ),
        },
        {
          heading: 'Your rights: export & permanent erasure',
          body: (
            <p>
              You can download a complete portable JSON copy of your personal data or
              permanently delete your account—including all database records and uploaded
              document files—at any time from your Security &amp; Privacy settings.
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
      title="Terms of Service"
      updated="Last updated December 2026"
      intro="Clear terms for using PassageAI responsibly."
      sections={[
        {
          heading: 'Service overview',
          body: (
            <p>
              PassageAI provides planning tools, public study-abroad catalogs, document
              organization, and AI-assisted drafting and interview practice for students
              preparing international applications.
            </p>
          ),
        },
        {
          heading: 'Account responsibility',
          body: (
            <p>
              Use a strong, unique password and keep your login credentials private. If you
              suspect unauthorized access, change your password immediately from Security
              &amp; Privacy to revoke all active sessions.
            </p>
          ),
        },
        {
          heading: 'Planning guidance, not legal advice',
          body: (
            <p>
              Readiness scores, visa risk checks, scholarship listings, and AI-generated
              drafts are informational planning aids. PassageAI does not guarantee admission,
              funding, or visa approval, and nothing in the app constitutes legal or
              immigration advice. Always confirm official requirements with the university or
              embassy.
            </p>
          ),
        },
        {
          heading: 'Acceptable use',
          body: (
            <p>
              Do not upload other people&apos;s personal documents without authorization,
              attempt to abuse AI quotas or bypass rate limits, or submit falsified
              information to any institution.
            </p>
          ),
        },
      ]}
    />
  )
}
