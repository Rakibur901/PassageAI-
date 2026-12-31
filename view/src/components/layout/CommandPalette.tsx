import {
  ArrowSquareOutIcon,
  MagnifyingGlassIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'

import { useAuth } from '@/hooks/useAuth'
import { OFFICIAL_COUNTRY_SOURCES } from '@/lib/official-sources'

export const COMMAND_PALETTE_EVENT = 'PassageAI:open-command-palette'

interface PaletteItem {
  id: string
  label: string
  description: string
  group: string
  action: { kind: 'route'; to: string } | { kind: 'external'; url: string }
  keywords?: string
  requiresAuth?: boolean
}

const BASE_ITEMS: PaletteItem[] = [
  { id: 'home', label: 'Home', description: 'PassageAI overview', group: 'Pages', action: { kind: 'route', to: '/' } },
  { id: 'dashboard', label: 'Dashboard', description: 'Readiness ring & workspace tools', group: 'Workspace', action: { kind: 'route', to: '/dashboard' }, requiresAuth: true },
  { id: 'profile', label: 'My Profile & Test Scores', description: 'Personal info, education, IELTS & SAT/GRE', group: 'Workspace', action: { kind: 'route', to: '/profile' }, keywords: 'sat gre gmat act ielts toefl', requiresAuth: true },
  { id: 'tools', label: 'Quick Toolkit', description: 'GPA, English test & currency converters', group: 'Public Tools', action: { kind: 'route', to: '/tools' }, keywords: 'gpa german bavarian currency ielts toefl pte duolingo calculator' },
  { id: 'universities', label: 'Universities', description: 'Search & compare 41 universities', group: 'Explore', action: { kind: 'route', to: '/universities' }, keywords: 'programs tuition compare' },
  { id: 'scholarships', label: 'Scholarships', description: 'Filter & compare 30 awards', group: 'Explore', action: { kind: 'route', to: '/scholarships' }, keywords: 'funding grant daad fulbright chevening' },
  { id: 'careers', label: 'Careers', description: 'Demand & salary outlook', group: 'Explore', action: { kind: 'route', to: '/careers' } },
  { id: 'hospitals', label: 'Hospitals', description: 'Healthcare & medical centers', group: 'Explore', action: { kind: 'route', to: '/hospitals' } },
  { id: 'doc-gen', label: 'AI Document Studio', description: 'SOP, cover letter, cold email & reviewer', group: 'AI Studio', action: { kind: 'route', to: '/document-generator' }, keywords: 'sop essay lor cv email ai', requiresAuth: true },
  { id: 'interview', label: 'Mock Visa Interview', description: 'AI visa officer practice with voice mode', group: 'AI Studio', action: { kind: 'route', to: '/interview' }, keywords: 'voice speech visa ai', requiresAuth: true },
  { id: 'documents', label: 'Documents Vault', description: 'Zero-upload local verification & files', group: 'Workspace', action: { kind: 'route', to: '/documents' }, keywords: 'passport nid upload privacy', requiresAuth: true },
  { id: 'document-check', label: 'Document Check', description: 'See missing & required visa files', group: 'Workspace', action: { kind: 'route', to: '/document-check' }, requiresAuth: true },
  { id: 'timeline', label: 'Timeline', description: 'Application tasks & .ics export', group: 'Planning', action: { kind: 'route', to: '/timeline' }, keywords: 'calendar deadline ics', requiresAuth: true },
  { id: 'tracking', label: 'Applications', description: 'Track statuses and tasks', group: 'Planning', action: { kind: 'route', to: '/tracking' }, requiresAuth: true },
  { id: 'appointments', label: 'Appointments', description: 'Embassy, biometrics & medical bookings', group: 'Planning', action: { kind: 'route', to: '/appointments' }, keywords: 'calendar ics embassy', requiresAuth: true },
  { id: 'reminders', label: 'Reminders & Weekly Digest', description: 'In-app alerts & email digest settings', group: 'Planning', action: { kind: 'route', to: '/reminders' }, keywords: 'email brevo digest', requiresAuth: true },
  { id: 'readiness', label: 'Readiness Score', description: 'Overall score & PDF report', group: 'Readiness', action: { kind: 'route', to: '/readiness' }, keywords: 'pdf print report', requiresAuth: true },
  { id: 'visa-risk', label: 'Visa Risk Check', description: 'Rule-based risk assessment', group: 'Readiness', action: { kind: 'route', to: '/visa-risk' }, requiresAuth: true },
  { id: 'readiness-review', label: 'Final Review', description: 'Blockers & warnings before submitting', group: 'Readiness', action: { kind: 'route', to: '/readiness-review' }, keywords: 'pdf print', requiresAuth: true },
  { id: 'financial-plan', label: 'Financial Plan', description: 'Estimate tuition & living costs', group: 'Finance', action: { kind: 'route', to: '/financial-plan' }, requiresAuth: true },
  { id: 'financial-assessment', label: 'Proof of Funds', description: 'Compare savings against visa minimums', group: 'Finance', action: { kind: 'route', to: '/financial-assessment' }, requiresAuth: true },
  { id: 'departure', label: 'Departure Plan', description: 'Flights, housing & pre-departure checklist', group: 'Travel', action: { kind: 'route', to: '/departure' }, requiresAuth: true },
  { id: 'arrival', label: 'Arrival Plan', description: 'First two weeks after landing', group: 'Travel', action: { kind: 'route', to: '/arrival' }, requiresAuth: true },
  { id: 'security', label: 'Security & Privacy', description: 'Password, data export & account deletion', group: 'Account', action: { kind: 'route', to: '/security' }, requiresAuth: true },
]

export function openCommandPalette() {
  window.dispatchEvent(new Event(COMMAND_PALETTE_EVENT))
}

export function CommandPalette() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [query, setQuery] = useState('')
  const inputRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        setOpen((current) => !current)
      } else if (event.key === 'Escape') {
        setOpen(false)
      }
    }

    function handleCustomOpen() {
      setOpen(true)
    }

    window.addEventListener('keydown', handleKeyDown)
    window.addEventListener(COMMAND_PALETTE_EVENT, handleCustomOpen)
    return () => {
      window.removeEventListener('keydown', handleKeyDown)
      window.removeEventListener(COMMAND_PALETTE_EVENT, handleCustomOpen)
    }
  }, [])

  useEffect(() => {
    if (open) {
      setQuery('')
      const id = window.setTimeout(() => inputRef.current?.focus(), 20)
      return () => window.clearTimeout(id)
    }
  }, [open])

  const allItems = useMemo<PaletteItem[]>(() => {
    const portalItems: PaletteItem[] = OFFICIAL_COUNTRY_SOURCES.map((source) => ({
      id: `portal-${source.country}`,
      label: `${source.country} — Official Visa Portal`,
      description: `${source.visaName} (${source.authority})`,
      group: 'Official Visa Portals',
      action: { kind: 'external', url: source.portalUrl },
      keywords: `${source.country} ${source.visaName} ${source.scholarshipName} visa embassy`,
    }))
    const visibleBase = user?.role === 'APPLICANT'
      ? BASE_ITEMS
      : BASE_ITEMS.filter((item) => !item.requiresAuth || (item.id === 'security' && Boolean(user)))
    return [...visibleBase, ...portalItems]
  }, [user])

  const filtered = useMemo(() => {
    const trimmed = query.trim().toLowerCase()
    if (!trimmed) {
      return allItems.slice(0, 14)
    }
    return allItems
      .filter((item) =>
        `${item.label} ${item.description} ${item.group} ${item.keywords ?? ''}`
          .toLowerCase()
          .includes(trimmed),
      )
      .slice(0, 16)
  }, [allItems, query])

  if (!open) {
    return null
  }

  function select(item: PaletteItem) {
    setOpen(false)
    if (item.action.kind === 'route') {
      navigate(item.action.to)
    } else {
      window.open(item.action.url, '_blank', 'noopener,noreferrer')
    }
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center px-4 pt-[12vh] print:hidden"
      role="dialog"
      aria-modal="true"
      aria-label="Quick search"
    >
      <button
        type="button"
        aria-label="Close quick search"
        onClick={() => setOpen(false)}
        className="bg-foreground/35 absolute inset-0 backdrop-blur-[3px]"
      />

      <div className="bg-card relative z-10 w-full max-w-xl overflow-hidden rounded-2xl border border-border/80 shadow-2xl">
        <div className="flex items-center gap-3 border-b border-border/80 px-4 py-3">
          <MagnifyingGlassIcon className="text-muted-foreground size-5 shrink-0" aria-hidden />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter' && filtered[0]) {
                event.preventDefault()
                select(filtered[0])
              }
            }}
            placeholder="Jump to a tool, page, calculator, or official visa portal…"
            className="text-foreground placeholder:text-muted-foreground w-full bg-transparent text-sm outline-none"
          />
          <button
            type="button"
            aria-label="Close"
            onClick={() => setOpen(false)}
            className="text-muted-foreground hover:text-foreground rounded-md p-1"
          >
            <XIcon className="size-4" aria-hidden />
          </button>
        </div>

        <div className="max-h-[55vh] overflow-y-auto p-2">
          {filtered.length === 0 ? (
            <p className="caption-2 text-muted-foreground px-3 py-8 text-center">
              No matching pages or official portals for “{query}”.
            </p>
          ) : (
            <ul className="space-y-0.5">
              {filtered.map((item) => (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => select(item)}
                    className="hover:bg-accent flex w-full items-center justify-between gap-3 rounded-xl px-3 py-2.5 text-left transition-colors"
                  >
                    <div className="min-w-0">
                      <p className="body-5 truncate">{item.label}</p>
                      <p className="caption-5 text-muted-foreground truncate">
                        {item.description}
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      <span className="text-muted-foreground hidden text-[11px] sm:inline">
                        {item.group}
                      </span>
                      {item.action.kind === 'external' ? (
                        <ArrowSquareOutIcon className="text-muted-foreground size-3.5" aria-hidden />
                      ) : null}
                    </div>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="bg-sand-50/70 text-muted-foreground flex items-center justify-between border-t border-border/70 px-4 py-2 text-[11px]">
          <span>Press Enter to open top result</span>
          <span>Esc to close</span>
        </div>
      </div>
    </div>
  )
}
