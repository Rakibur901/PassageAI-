import {
  CheckCircleIcon,
  CircleNotchIcon,
  LightbulbIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { reviewDocumentDraft } from '@/api/generatedDocuments'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Progress } from '@/components/ui/progress'
import { Textarea } from '@/components/ui/textarea'
import type {
  DocumentReviewResult,
  GeneratedDocType,
  ReviewMode,
} from '@/types/generatedDocument'

interface SopReviewerCardProps {
  docType: GeneratedDocType
  applicationId?: string
  activeDraftContent?: string
  activeUniversityName?: string | null
  activeProgramName?: string | null
}

function RubricBar({ label, score }: { label: string; score: number }) {
  return (
    <div className="space-y-1">
      <div className="flex items-center justify-between text-xs">
        <span className="text-muted-foreground font-medium">{label}</span>
        <span className="text-foreground font-semibold tabular-nums">
          {score}/100
        </span>
      </div>
      <Progress value={score} className="h-1.5" />
    </div>
  )
}

export function SopReviewerCard({
  docType,
  applicationId,
  activeDraftContent,
  activeUniversityName,
  activeProgramName,
}: SopReviewerCardProps) {
  const [content, setContent] = useState('')
  const [reviewMode, setReviewMode] = useState<ReviewMode>('ESSAY')
  const [reviewing, setReviewing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<DocumentReviewResult | null>(null)

  async function runReview(textToReview: string) {
    const trimmed = textToReview.trim()
    if (trimmed.length < 40) {
      setError('Paste at least a short paragraph (40+ characters) to audit.')
      return
    }
    setError(null)
    setReviewing(true)
    try {
      const response = await reviewDocumentDraft({
        docType,
        reviewMode,
        content: trimmed,
        applicationId: applicationId || null,
        targetUniversity: activeUniversityName ?? null,
        targetProgram: activeProgramName ?? null,
      })
      setResult(response)
    } catch (reviewError: unknown) {
      setError(
        getApiErrorMessage(reviewError, 'Unable to review this draft right now.'),
      )
    } finally {
      setReviewing(false)
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    void runReview(content)
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <CardTitle className="flex items-center gap-2">
              <SparkleIcon weight="duotone" className="text-brand-600 size-5" />
              AI SOP, Essay &amp; CV Reviewer
            </CardTitle>
            <CardDescription>
              Audit an essay draft or switch to Academic CV / Resume mode for ATS
              clarity, metrics, and research-fit feedback.
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <div className="bg-muted inline-flex rounded-lg p-0.5 text-xs">
              <button
                type="button"
                aria-pressed={reviewMode === 'ESSAY'}
                onClick={() => setReviewMode('ESSAY')}
                className={
                  reviewMode === 'ESSAY'
                    ? 'bg-card text-foreground rounded-md px-2.5 py-1 font-semibold shadow-xs'
                    : 'text-muted-foreground rounded-md px-2.5 py-1 font-medium'
                }
              >
                SOP / Essay
              </button>
              <button
                type="button"
                aria-pressed={reviewMode === 'CV'}
                onClick={() => setReviewMode('CV')}
                className={
                  reviewMode === 'CV'
                    ? 'bg-card text-foreground rounded-md px-2.5 py-1 font-semibold shadow-xs'
                    : 'text-muted-foreground rounded-md px-2.5 py-1 font-medium'
                }
              >
                Academic CV
              </button>
            </div>
            {activeDraftContent && activeDraftContent.trim().length >= 40 ? (
              <Button
                type="button"
                size="sm"
                variant="outline"
                disabled={reviewing}
                onClick={() => {
                  setReviewMode('ESSAY')
                  setContent(activeDraftContent)
                  void runReview(activeDraftContent)
                }}
              >
                Review open draft
              </Button>
            ) : null}
          </div>
        </div>
      </CardHeader>

      <CardContent className="space-y-5">
        <form className="space-y-3" onSubmit={handleSubmit}>
          <div className="space-y-1.5">
            <Label htmlFor="sop-review-input">
              {reviewMode === 'CV' ? 'Paste your CV / Resume text' : 'Your draft text'}
            </Label>
            <Textarea
              id="sop-review-input"
              rows={5}
              maxLength={20000}
              value={content}
              onChange={(event) => setContent(event.target.value)}
              placeholder={
                reviewMode === 'CV'
                  ? 'Paste the text of your CV/resume (Education, Research, Projects, Experience, Publications)…'
                  : 'Paste your Statement of Purpose, motivation letter, or cover letter here to get structured feedback without rewriting your voice…'
              }
            />
          </div>

          {error ? <Alert variant="destructive">{error}</Alert> : null}

          <Button type="submit" disabled={reviewing || content.trim().length < 40}>
            {reviewing ? (
              <>
                <CircleNotchIcon className="size-4 animate-spin" />
                Reviewing draft…
              </>
            ) : (
              <>
                <SparkleIcon weight="fill" className="size-4" />
                Audit my draft
              </>
            )}
          </Button>
        </form>

        {result ? (
          <div className="bg-sand-50/80 space-y-5 rounded-2xl border border-border/80 p-5">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="heading-4 tabular-nums">
                    {result.overallScore}/100
                  </span>
                  <Badge
                    tone={
                      result.overallScore >= 80
                        ? 'success'
                        : result.overallScore >= 60
                          ? 'brand'
                          : 'neutral'
                    }
                  >
                    {result.overallScore >= 80
                      ? 'Strong draft'
                      : result.overallScore >= 60
                        ? 'Good foundation'
                        : 'Needs revision'}
                  </Badge>
                </div>
                <p className="body-6 text-muted-foreground max-w-xl">
                  {result.summary}
                </p>
              </div>
              <span className="caption-4 text-muted-foreground tabular-nums">
                {result.wordCount} words
              </span>
            </div>

            <div className="grid gap-4 sm:grid-cols-3">
              <RubricBar label="Clarity & Voice" score={result.clarityScore} />
              <RubricBar label="Structure" score={result.structureScore} />
              <RubricBar label="Program Fit" score={result.fitScore} />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="bg-card space-y-2 rounded-xl border border-border/70 p-4">
                <p className="title-4 flex items-center gap-1.5 text-emerald-600 dark:text-emerald-400">
                  <CheckCircleIcon weight="fill" className="size-4" />
                  Strengths
                </p>
                <ul className="space-y-1.5 text-sm text-muted-foreground">
                  {result.strengths.map((item) => (
                    <li key={item}>• {item}</li>
                  ))}
                </ul>
              </div>

              <div className="bg-card space-y-2 rounded-xl border border-border/70 p-4">
                <p className="title-4 text-brand-600 flex items-center gap-1.5">
                  <LightbulbIcon weight="duotone" className="size-4" />
                  Recommended fixes
                </p>
                <ul className="space-y-1.5 text-sm text-muted-foreground">
                  {result.improvements.map((item) => (
                    <li key={item}>• {item}</li>
                  ))}
                </ul>
              </div>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
