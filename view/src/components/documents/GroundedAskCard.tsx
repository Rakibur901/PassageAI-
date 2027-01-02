import {
  ArrowSquareOutIcon,
  BookOpenTextIcon,
  CircleNotchIcon,
  PaperPlaneTiltIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { askGroundedKnowledge } from '@/api/generatedDocuments'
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
import { Input } from '@/components/ui/input'
import type { RagQueryResult } from '@/types/generatedDocument'

interface GroundedAskCardProps {
  defaultCountry?: string | null
}

const SAMPLE_QUESTIONS = [
  'What do I need for a Germany student visa blocked account?',
  'What are key UK student visa interview checks?',
  'What documents matter most for a Canada Study Permit?',
] as const

export function GroundedAskCard({ defaultCountry }: GroundedAskCardProps) {
  const [question, setQuestion] = useState('')
  const [country, setCountry] = useState(defaultCountry ?? '')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<RagQueryResult | null>(null)

  async function runQuery(text: string) {
    const trimmed = text.trim()
    if (trimmed.length < 5) {
      setError('Ask a question with at least 5 characters.')
      return
    }
    setError(null)
    setLoading(true)
    try {
      const response = await askGroundedKnowledge(trimmed, country.trim() || null)
      setResult(response)
    } catch (askError) {
      setError(getApiErrorMessage(askError, 'Could not answer that question right now.'))
    } finally {
      setLoading(false)
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    void runQuery(question)
  }

  return (
    <Card>
      <CardHeader className="pb-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
              <BookOpenTextIcon weight="duotone" className="size-5" aria-hidden />
            </span>
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <CardTitle className="title-2">Ask with Official Citations (RAG)</CardTitle>
                <Badge tone="brand">
                  <SparkleIcon weight="fill" className="size-3" />
                  Grounded
                </Badge>
              </div>
              <CardDescription>
                Ask visa, scholarship, or essay-style questions and get answers backed by official government portals.
              </CardDescription>
            </div>
          </div>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        <form onSubmit={handleSubmit} className="grid gap-2.5 sm:grid-cols-[1fr_170px_auto]">
          <Input
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="e.g. What does Germany check for a student visa?"
            aria-label="Ask a grounded study-abroad question"
          />
          <Input
            value={country}
            onChange={(e) => setCountry(e.target.value)}
            placeholder="Country (optional)"
            aria-label="Target country filter"
          />
          <Button type="submit" disabled={loading}>
            {loading ? (
              <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
            ) : (
              <PaperPlaneTiltIcon weight="fill" className="size-4" aria-hidden />
            )}
            Ask
          </Button>
        </form>

        <div className="flex flex-wrap gap-1.5">
          {SAMPLE_QUESTIONS.map((sample) => (
            <button
              key={sample}
              type="button"
              onClick={() => {
                setQuestion(sample)
                void runQuery(sample)
              }}
              className="bg-sand-50 hover:border-brand-300 border-border/80 text-muted-foreground hover:text-foreground rounded-full border px-2.5 py-1 text-[11px] font-medium transition-colors"
            >
              {sample}
            </button>
          ))}
        </div>

        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {result ? (
          <div className="bg-sand-50/70 border-border/80 space-y-3 rounded-xl border p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="title-4">Answer</p>
              <Badge tone={result.retrievalMethod === 'vector' ? 'success' : 'neutral'}>
                {result.retrievalMethod === 'vector' ? 'Vector RAG' : 'Lexical RAG'}
              </Badge>
            </div>
            <p className="body-5 text-foreground whitespace-pre-wrap">{result.answer}</p>

            {result.citations.length > 0 ? (
              <div className="space-y-1.5 border-t border-border/70 pt-3">
                <p className="caption-4 text-muted-foreground uppercase tracking-wider">
                  Sources cited
                </p>
                <ul className="space-y-1.5">
                  {result.citations.map((cit, index) => (
                    <li
                      key={cit.id}
                      className="bg-card border-border/70 flex flex-wrap items-start justify-between gap-2 rounded-lg border px-3 py-2 text-xs"
                    >
                      <div className="min-w-0 flex-1">
                        <span className="text-brand-700 mr-1.5 font-bold">[{index + 1}]</span>
                        <span className="font-semibold">{cit.title}</span>
                        <p className="text-muted-foreground mt-0.5 line-clamp-2">{cit.snippet}</p>
                      </div>
                      <a
                        href={cit.url}
                        target="_blank"
                        rel="noreferrer"
                        className="text-brand-600 inline-flex shrink-0 items-center gap-1 font-semibold hover:underline"
                      >
                        Portal
                        <ArrowSquareOutIcon className="size-3.5" aria-hidden />
                      </a>
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
