import {
  CheckCircleIcon,
  CircleNotchIcon,
  FileTextIcon,
  LockKeyIcon,
  ScanIcon,
} from '@phosphor-icons/react'
import { useRef, useState, type ChangeEvent } from 'react'

import { addLanguageTest, addStandardizedTest } from '@/api/applicants'
import { getApiErrorMessage } from '@/api/errors'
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
import { Label } from '@/components/ui/label'
import { Progress } from '@/components/ui/progress'
import { Textarea } from '@/components/ui/textarea'
import {
  extractScoreReportLocally,
  parseScoreText,
  type ParsedScoreResult,
} from '@/lib/score-ocr'
import type { ApplicantProfile } from '@/types/applicant'

interface ScoreOcrAutoFillCardProps {
  onSaved: (updated: ApplicantProfile) => void
}

function todayIso(): string {
  return new Date().toISOString().slice(0, 10)
}

export function ScoreOcrAutoFillCard({ onSaved }: ScoreOcrAutoFillCardProps) {
  const inputRef = useRef<HTMLInputElement>(null)
  const [pasteMode, setPasteMode] = useState(false)
  const [pastedText, setPastedText] = useState('')
  const [processing, setProcessing] = useState(false)
  const [progress, setProgress] = useState(0)
  const [stage, setStage] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [parsed, setParsed] = useState<ParsedScoreResult | null>(null)
  const [testDate, setTestDate] = useState(todayIso())
  const [saving, setSaving] = useState<'lang' | 'std' | null>(null)
  const [savedNote, setSavedNote] = useState<string | null>(null)

  async function handleFileChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) {
      return
    }
    setError(null)
    setSavedNote(null)
    setParsed(null)
    setProcessing(true)
    setProgress(5)
    setStage('Preparing local reader…')

    try {
      const result = await extractScoreReportLocally(file, (pct, label) => {
        setProgress(pct)
        setStage(label)
      })
      setParsed(result)
      const detectedDate =
        result.languageTest?.testDate ?? result.standardizedTest?.testDate
      if (detectedDate) {
        setTestDate(detectedDate)
      }
      if (!result.languageTest && !result.standardizedTest && !result.gpa) {
        setError(
          'No IELTS, TOEFL, PTE, Duolingo, SAT, GRE, GMAT, ACT, or GPA score was recognized. Try pasting the score lines directly.',
        )
      }
    } catch (scanError) {
      setError(
        scanError instanceof Error
          ? scanError.message
          : 'Could not scan that file locally.',
      )
    } finally {
      setProcessing(false)
    }
  }

  function handleParsePasted() {
    setError(null)
    setSavedNote(null)
    if (pastedText.trim().length < 6) {
      setError('Paste a score line such as "IELTS Overall Band: 7.5" or "GRE Verbal 158 Quant 167".')
      return
    }
    const result = parseScoreText(pastedText)
    setParsed(result)
    const detectedDate =
      result.languageTest?.testDate ?? result.standardizedTest?.testDate
    if (detectedDate) {
      setTestDate(detectedDate)
    }
    if (!result.languageTest && !result.standardizedTest && !result.gpa) {
      setError('No supported test score detected in that text yet.')
    }
  }

  async function saveDetectedLanguage() {
    if (!parsed?.languageTest) return
    setError(null)
    setSaving('lang')
    try {
      const updated = await addLanguageTest({
        testType: parsed.languageTest.testType,
        overallScore: parsed.languageTest.overallScore,
        testDate,
        expiryDate: null,
      })
      onSaved(updated)
      setSavedNote(
        `Saved ${parsed.languageTest.testType} ${parsed.languageTest.overallScore} to your profile.`,
      )
    } catch (saveError) {
      setError(getApiErrorMessage(saveError, 'Could not save the language test.'))
    } finally {
      setSaving(null)
    }
  }

  async function saveDetectedStandardized() {
    if (!parsed?.standardizedTest) return
    setError(null)
    setSaving('std')
    try {
      const updated = await addStandardizedTest({
        testType: parsed.standardizedTest.testType,
        totalScore: parsed.standardizedTest.totalScore,
        verbalScore: parsed.standardizedTest.verbalScore,
        quantScore: parsed.standardizedTest.quantScore,
        writingScore: parsed.standardizedTest.writingScore,
        testDate,
        expiryDate: null,
      })
      onSaved(updated)
      setSavedNote(
        `Saved ${parsed.standardizedTest.testType} ${parsed.standardizedTest.totalScore} to your profile.`,
      )
    } catch (saveError) {
      setError(getApiErrorMessage(saveError, 'Could not save the standardized test.'))
    } finally {
      setSaving(null)
    }
  }

  return (
    <Card className="border-brand-200/80 bg-brand-50/30 dark:bg-brand-950/15">
      <CardHeader className="pb-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-100 text-brand-700 flex size-10 shrink-0 items-center justify-center rounded-xl">
              <ScanIcon weight="duotone" className="size-5" aria-hidden />
            </span>
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <CardTitle className="title-2">Smart Score Auto-Fill (Local OCR)</CardTitle>
                <Badge tone="success">
                  <LockKeyIcon weight="fill" className="size-3" />
                  100% on-device · Zero upload
                </Badge>
              </div>
              <CardDescription>
                Drop an IELTS, TOEFL, PTE, Duolingo, SAT, GRE, GMAT, or ACT score sheet (PDF or image) to extract scores inside your browser — nothing is ever uploaded.
              </CardDescription>
            </div>
          </div>

          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => setPasteMode((prev) => !prev)}
          >
            <FileTextIcon className="size-4" aria-hidden />
            {pasteMode ? 'Scan file instead' : 'Paste text instead'}
          </Button>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {!pasteMode ? (
          <div className="flex flex-wrap items-center gap-3">
            <input
              ref={inputRef}
              type="file"
              accept=".pdf,.png,.jpg,.jpeg,.webp,.txt,application/pdf,image/*,text/plain"
              className="hidden"
              onChange={handleFileChange}
            />
            <Button
              type="button"
              variant="outline"
              disabled={processing}
              onClick={() => inputRef.current?.click()}
            >
              {processing ? (
                <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
              ) : (
                <ScanIcon weight="duotone" className="size-4" aria-hidden />
              )}
              {processing ? stage || 'Scanning…' : 'Choose PDF or screenshot'}
            </Button>
            <span className="caption-4 text-muted-foreground">
              Supports PDF, PNG, JPG, WEBP, TXT
            </span>
          </div>
        ) : (
          <div className="space-y-2">
            <Textarea
              rows={3}
              value={pastedText}
              onChange={(e) => setPastedText(e.target.value)}
              placeholder="Paste text from your score email/PDF, e.g. IELTS Overall Band Score: 7.5, Test Date: 14 May 2026"
            />
            <Button type="button" size="sm" variant="outline" onClick={handleParsePasted}>
              Detect scores
            </Button>
          </div>
        )}

        {processing ? (
          <div className="space-y-1.5">
            <Progress value={progress} aria-label="Local OCR progress" className="h-1.5" />
            <p className="caption-4 text-muted-foreground">
              {stage} ({progress}%)
            </p>
          </div>
        ) : null}

        {error ? <Alert variant="destructive">{error}</Alert> : null}
        {savedNote ? (
          <Alert>
            <span className="inline-flex items-center gap-1.5">
              <CheckCircleIcon weight="fill" className="text-success size-4" />
              {savedNote}
            </span>
          </Alert>
        ) : null}

        {parsed && (parsed.languageTest || parsed.standardizedTest || parsed.gpa) ? (
          <div className="bg-card border-border/80 space-y-3 rounded-xl border p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="title-4">Detected details — confirm before saving</p>
              <div className="flex items-center gap-2">
                <Label htmlFor="ocr-test-date" className="caption-4 text-muted-foreground">
                  Test date
                </Label>
                <Input
                  id="ocr-test-date"
                  type="date"
                  value={testDate}
                  onChange={(e) => setTestDate(e.target.value)}
                  className="h-8 w-40 text-xs"
                />
              </div>
            </div>

            {parsed.languageTest ? (
              <div className="bg-sand-50/80 border-border/70 flex flex-wrap items-center justify-between gap-3 rounded-lg border px-3 py-2.5">
                <div>
                  <p className="title-4">
                    {parsed.languageTest.testType}: {parsed.languageTest.overallScore}
                  </p>
                  <p className="caption-4 text-muted-foreground">
                    {parsed.languageTest.confidenceLabel}
                  </p>
                </div>
                <Button
                  type="button"
                  size="sm"
                  disabled={saving === 'lang'}
                  onClick={saveDetectedLanguage}
                >
                  {saving === 'lang' ? 'Saving…' : 'Save language score'}
                </Button>
              </div>
            ) : null}

            {parsed.standardizedTest ? (
              <div className="bg-sand-50/80 border-border/70 flex flex-wrap items-center justify-between gap-3 rounded-lg border px-3 py-2.5">
                <div>
                  <p className="title-4">
                    {parsed.standardizedTest.testType}: {parsed.standardizedTest.totalScore}
                    {parsed.standardizedTest.verbalScore != null ||
                    parsed.standardizedTest.quantScore != null
                      ? ` (V/R&W ${parsed.standardizedTest.verbalScore ?? '—'} · Q/M ${parsed.standardizedTest.quantScore ?? '—'}${parsed.standardizedTest.writingScore != null ? ` · AW ${parsed.standardizedTest.writingScore}` : ''})`
                      : ''}
                  </p>
                  <p className="caption-4 text-muted-foreground">
                    {parsed.standardizedTest.confidenceLabel}
                  </p>
                </div>
                <Button
                  type="button"
                  size="sm"
                  disabled={saving === 'std'}
                  onClick={saveDetectedStandardized}
                >
                  {saving === 'std' ? 'Saving…' : 'Save test score'}
                </Button>
              </div>
            ) : null}

            {parsed.gpa ? (
              <p className="caption-3 text-muted-foreground">
                Also detected GPA: <span className="text-foreground font-semibold">{parsed.gpa.value} / {parsed.gpa.scale}</span> — add or edit it in the Education section above.
              </p>
            ) : null}
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
