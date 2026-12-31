import {
  CheckIcon,
  CircleNotchIcon,
  CopyIcon,
  EnvelopeSimpleIcon,
  NotePencilIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { generateColdEmail } from '@/api/generatedDocuments'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import type { ColdEmailResult } from '@/types/generatedDocument'

interface ColdEmailAndLorCardProps {
  defaultUniversity?: string | null
  defaultProgram?: string | null
  defaultIntake?: string | null
}

function CopyButton({ text, label = 'Copy' }: { text: string; label?: string }) {
  const [copied, setCopied] = useState(false)

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      // Clipboard API may be unavailable on insecure contexts.
    }
  }

  return (
    <Button type="button" variant="outline" size="sm" onClick={() => void handleCopy()}>
      {copied ? (
        <>
          <CheckIcon className="text-success size-4" aria-hidden />
          Copied
        </>
      ) : (
        <>
          <CopyIcon className="size-4" aria-hidden />
          {label}
        </>
      )}
    </Button>
  )
}

export function ColdEmailAndLorCard({
  defaultUniversity,
  defaultProgram,
  defaultIntake,
}: ColdEmailAndLorCardProps) {
  const [tab, setTab] = useState<'COLD_EMAIL' | 'LOR_BRIEF'>('COLD_EMAIL')

  // Cold email state
  const [professorName, setProfessorName] = useState('')
  const [universityName, setUniversityName] = useState(defaultUniversity ?? '')
  const [programName, setProgramName] = useState(defaultProgram ?? '')
  const [researchTopic, setResearchTopic] = useState('')
  const [paperOrLab, setPaperOrLab] = useState('')
  const [applicantName, setApplicantName] = useState('')
  const [applicantSummary, setApplicantSummary] = useState('')
  const [intendedIntake, setIntendedIntake] = useState(defaultIntake ?? 'Fall 2027')
  const [country, setCountry] = useState('')
  const [generating, setGenerating] = useState(false)
  const [emailError, setEmailError] = useState<string | null>(null)
  const [emailResult, setEmailResult] = useState<ColdEmailResult | null>(null)

  // LOR brief state (100% client-side, instant, zero AI quota used)
  const [recommenderName, setRecommenderName] = useState('')
  const [lorRelationship, setLorRelationship] = useState('')
  const [lorPrograms, setLorPrograms] = useState(
    [defaultProgram, defaultUniversity].filter(Boolean).join(' at '),
  )
  const [lorDeadline, setLorDeadline] = useState('')
  const [lorHighlights, setLorHighlights] = useState('')
  const [lorGoals, setLorGoals] = useState('')

  async function handleColdEmailSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setEmailError(null)
    if (
      professorName.trim().length < 2 ||
      universityName.trim().length < 2 ||
      researchTopic.trim().length < 5 ||
      applicantSummary.trim().length < 15
    ) {
      setEmailError(
        'Please enter professor name, university, research topic, and a brief summary (15+ characters) of your background.',
      )
      return
    }

    setGenerating(true)
    try {
      const response = await generateColdEmail({
        professorName: professorName.trim(),
        universityName: universityName.trim(),
        programName: programName.trim() || null,
        researchTopic: researchTopic.trim(),
        paperOrLab: paperOrLab.trim() || null,
        applicantName: applicantName.trim() || null,
        applicantSummary: applicantSummary.trim(),
        intendedIntake: intendedIntake.trim() || null,
        country: country.trim() || null,
      })
      setEmailResult(response)
    } catch (err: unknown) {
      setEmailError(
        getApiErrorMessage(err, 'Unable to generate the cold email right now.'),
      )
    } finally {
      setGenerating(false)
    }
  }

  const lorBriefText = [
    `Subject: Recommendation letter details${lorPrograms ? ` — ${lorPrograms}` : ''}`,
    '',
    `Dear ${recommenderName.trim() || 'Professor'},`,
    '',
    'Thank you very much for agreeing to write a letter of recommendation for me. Here is a short summary to make the process as easy as possible:',
    '',
    `- Target program(s): ${lorPrograms.trim() || '[Add university & program names]'}`,
    `- Submission deadline: ${lorDeadline.trim() || '[Add deadline]'}`,
    `- How we worked together: ${lorRelationship.trim() || '[Course / thesis / lab role & dates]'}`,
    '',
    'Key projects, courses, or outcomes you may wish to mention:',
    lorHighlights.trim() || '- [Add 2–3 concrete achievements, grades, or research contributions]',
    '',
    'My goals for graduate study:',
    lorGoals.trim() || '[1–2 sentences on what you plan to study and why]',
    '',
    'I have also attached my latest CV and Statement of Purpose draft. Please let me know if you need any additional information.',
    '',
    'Warm regards,',
    applicantName.trim() || '[Your Name]',
  ].join('\n')

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <CardTitle className="flex items-center gap-2">
              {tab === 'COLD_EMAIL' ? (
                <EnvelopeSimpleIcon weight="duotone" className="text-brand-600 size-5" />
              ) : (
                <NotePencilIcon weight="duotone" className="text-brand-600 size-5" />
              )}
              Graduate &amp; PhD Outreach Kit
            </CardTitle>
            <CardDescription>
              Draft concise professor inquiry emails (AI) or build a ready-to-send
              LOR brag sheet for recommenders (instant, zero quota).
            </CardDescription>
          </div>
          <div className="bg-muted inline-flex rounded-lg p-0.5 text-xs">
            <button
              type="button"
              aria-pressed={tab === 'COLD_EMAIL'}
              onClick={() => setTab('COLD_EMAIL')}
              className={
                tab === 'COLD_EMAIL'
                  ? 'bg-card text-foreground rounded-md px-2.5 py-1 font-semibold shadow-xs'
                  : 'text-muted-foreground rounded-md px-2.5 py-1 font-medium'
              }
            >
              Professor Cold Email
            </button>
            <button
              type="button"
              aria-pressed={tab === 'LOR_BRIEF'}
              onClick={() => setTab('LOR_BRIEF')}
              className={
                tab === 'LOR_BRIEF'
                  ? 'bg-card text-foreground rounded-md px-2.5 py-1 font-semibold shadow-xs'
                  : 'text-muted-foreground rounded-md px-2.5 py-1 font-medium'
              }
            >
              LOR Brief Builder
            </button>
          </div>
        </div>
      </CardHeader>

      <CardContent>
        {tab === 'COLD_EMAIL' ? (
          <div className="space-y-5">
            <form className="space-y-4" onSubmit={(e) => void handleColdEmailSubmit(e)}>
              <div className="grid gap-4 sm:grid-cols-2">
                <FormField id="ce-prof" label="Professor / PI name">
                  <Input
                    id="ce-prof"
                    placeholder="Dr. Anna Mueller"
                    value={professorName}
                    onChange={(e) => setProfessorName(e.target.value)}
                    required
                  />
                </FormField>
                <FormField id="ce-uni" label="University">
                  <Input
                    id="ce-uni"
                    placeholder="Technical University of Munich"
                    value={universityName}
                    onChange={(e) => setUniversityName(e.target.value)}
                    required
                  />
                </FormField>
                <FormField id="ce-program" label="Target program (optional)">
                  <Input
                    id="ce-program"
                    placeholder="PhD in Computer Science"
                    value={programName}
                    onChange={(e) => setProgramName(e.target.value)}
                  />
                </FormField>
                <FormField id="ce-intake" label="Target intake">
                  <Input
                    id="ce-intake"
                    placeholder="Fall 2027"
                    value={intendedIntake}
                    onChange={(e) => setIntendedIntake(e.target.value)}
                  />
                </FormField>
                <FormField id="ce-topic" label="Shared research topic">
                  <Input
                    id="ce-topic"
                    placeholder="Efficient LLM inference & quantization"
                    value={researchTopic}
                    onChange={(e) => setResearchTopic(e.target.value)}
                    required
                  />
                </FormField>
                <FormField id="ce-paper" label="Specific paper or lab (optional)">
                  <Input
                    id="ce-paper"
                    placeholder="Your 2025 paper on sparse attention"
                    value={paperOrLab}
                    onChange={(e) => setPaperOrLab(e.target.value)}
                  />
                </FormField>
                <FormField id="ce-name" label="Your name (optional)">
                  <Input
                    id="ce-name"
                    placeholder="Rakibur Rahman"
                    value={applicantName}
                    onChange={(e) => setApplicantName(e.target.value)}
                  />
                </FormField>
                <FormField id="ce-country" label="Destination country (optional)">
                  <Input
                    id="ce-country"
                    placeholder="Germany"
                    value={country}
                    onChange={(e) => setCountry(e.target.value)}
                  />
                </FormField>
              </div>

              <FormField
                id="ce-summary"
                label="Your concrete background facts (never exaggerated)"
              >
                <Textarea
                  id="ce-summary"
                  rows={3}
                  maxLength={1500}
                  value={applicantSummary}
                  onChange={(e) => setApplicantSummary(e.target.value)}
                  placeholder="e.g. BSc CS (CGPA 3.8/4.0), built a Python inference pipeline reducing latency by 35%, thesis on model pruning."
                  required
                />
              </FormField>

              {emailError ? <Alert variant="destructive">{emailError}</Alert> : null}

              <Button type="submit" disabled={generating}>
                {generating ? (
                  <>
                    <CircleNotchIcon className="size-4 animate-spin" />
                    Drafting email…
                  </>
                ) : (
                  <>
                    <EnvelopeSimpleIcon weight="fill" className="size-4" />
                    Generate cold email
                  </>
                )}
              </Button>
            </form>

            {emailResult ? (
              <div className="bg-sand-50/80 space-y-3 rounded-xl border border-border/80 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="title-4">Draft ready</p>
                  <div className="flex gap-2">
                    <CopyButton text={emailResult.subject} label="Copy subject" />
                    <CopyButton text={emailResult.body} label="Copy body" />
                  </div>
                </div>
                <div className="bg-card rounded-lg border border-border/70 px-3 py-2 text-sm">
                  <span className="text-muted-foreground font-medium">Subject: </span>
                  <span className="font-semibold">{emailResult.subject}</span>
                </div>
                <pre className="bg-card whitespace-pre-wrap rounded-lg border border-border/70 p-3 font-sans text-sm leading-relaxed">
                  {emailResult.body}
                </pre>
              </div>
            ) : null}
          </div>
        ) : (
          <div className="grid gap-5 lg:grid-cols-2">
            <div className="space-y-3">
              <FormField id="lor-name" label="Recommender name">
                <Input
                  id="lor-name"
                  placeholder="Dr. Rahman"
                  value={recommenderName}
                  onChange={(e) => setRecommenderName(e.target.value)}
                />
              </FormField>
              <FormField id="lor-rel" label="Relationship & dates">
                <Input
                  id="lor-rel"
                  placeholder="Thesis supervisor, Jan 2025 – Dec 2025"
                  value={lorRelationship}
                  onChange={(e) => setLorRelationship(e.target.value)}
                />
              </FormField>
              <FormField id="lor-programs" label="Target program(s)">
                <Input
                  id="lor-programs"
                  placeholder="PhD CS at TU Munich & ETH Zurich"
                  value={lorPrograms}
                  onChange={(e) => setLorPrograms(e.target.value)}
                />
              </FormField>
              <FormField id="lor-deadline" label="Submission deadline">
                <Input
                  id="lor-deadline"
                  placeholder="15 March 2027"
                  value={lorDeadline}
                  onChange={(e) => setLorDeadline(e.target.value)}
                />
              </FormField>
              <FormField id="lor-highlights" label="Key achievements / courses">
                <Textarea
                  id="lor-highlights"
                  rows={3}
                  placeholder="- Top 5% in Distributed Systems&#10;- Built benchmark suite cutting latency by 35%"
                  value={lorHighlights}
                  onChange={(e) => setLorHighlights(e.target.value)}
                />
              </FormField>
              <FormField id="lor-goals" label="Your study goals">
                <Textarea
                  id="lor-goals"
                  rows={2}
                  placeholder="Pursue doctoral research in reliable, energy-efficient AI systems."
                  value={lorGoals}
                  onChange={(e) => setLorGoals(e.target.value)}
                />
              </FormField>
            </div>

            <div className="bg-sand-50/80 flex flex-col gap-3 rounded-xl border border-border/80 p-4">
              <div className="flex items-center justify-between gap-2">
                <p className="title-4">Ready-to-send LOR brief</p>
                <CopyButton text={lorBriefText} label="Copy brief" />
              </div>
              <pre className="bg-card flex-1 whitespace-pre-wrap rounded-lg border border-border/70 p-3 font-sans text-xs leading-relaxed">
                {lorBriefText}
              </pre>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  )
}
