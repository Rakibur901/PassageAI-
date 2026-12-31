import {
  ArrowsLeftRightIcon,
  CalculatorIcon,
  CurrencyCircleDollarIcon,
  GraduationCapIcon,
  TranslateIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { AppHeader } from '@/components/layout/AppHeader'
import { Badge } from '@/components/ui/badge'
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
import { Select } from '@/components/ui/select'
import { useI18n } from '@/context/i18n-context'
import {
  ENGLISH_CONCORDANCE,
  FALLBACK_USD_RATES,
  SUPPORTED_CURRENCIES,
  convertGrade,
  matchEnglishBand,
  type EnglishExam,
  type GradeScale,
} from '@/lib/converters'

function GpaConverterCard() {
  const { t } = useI18n()
  const [scale, setScale] = useState<GradeScale>('GPA_4')
  const [value, setValue] = useState('3.75')
  const [passPercent, setPassPercent] = useState('40')

  const numeric = Number(value)
  const passNum = Number(passPercent)
  const valid = value.trim() !== '' && Number.isFinite(numeric)
  const result = valid
    ? convertGrade(scale, numeric, Number.isFinite(passNum) ? passNum : 40)
    : null

  return (
    <Card>
      <CardHeader className="gap-2">
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
            <GraduationCapIcon weight="duotone" className="size-6" aria-hidden />
          </span>
          <div>
            <CardTitle>{t('toolkit.gpaTitle')}</CardTitle>
            <CardDescription>
              Convert between 4.0 CGPA, 5.0 scale, percentage, UK Honours, and
              the German Bavarian scale (1.0–4.0).
            </CardDescription>
          </div>
        </div>
      </CardHeader>
      <CardContent className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-3">
          <FormField id="grade-scale" label="Input scale">
            <Select
              id="grade-scale"
              value={scale}
              onChange={(event) => {
                const next = event.target.value as GradeScale
                setScale(next)
                setValue(
                  next === 'GPA_4'
                    ? '3.75'
                    : next === 'GPA_5'
                      ? '4.80'
                      : next === 'PERCENT'
                        ? '85'
                        : '1.7',
                )
              }}
            >
              <option value="GPA_4">4.0 CGPA scale</option>
              <option value="GPA_5">5.0 scale (HSC / SSC)</option>
              <option value="PERCENT">Percentage (0–100%)</option>
              <option value="GERMAN">German grade (1.0–5.0)</option>
            </Select>
          </FormField>

          <FormField id="grade-value" label="Your grade">
            <Input
              id="grade-value"
              type="number"
              step="0.01"
              inputMode="decimal"
              value={value}
              onChange={(event) => setValue(event.target.value)}
            />
          </FormField>

          <FormField
            id="grade-pass"
            label="University pass mark (%)"
          >
            <Input
              id="grade-pass"
              type="number"
              min="30"
              max="65"
              step="1"
              value={passPercent}
              onChange={(event) => setPassPercent(event.target.value)}
            />
          </FormField>
        </div>

        {result ? (
          <div className="space-y-3">
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
                <p className="caption-4 text-muted-foreground">4.0 CGPA</p>
                <p className="heading-5 mt-1 tabular-nums">{result.gpa4.toFixed(2)}</p>
              </div>
              <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
                <p className="caption-4 text-muted-foreground">German (Bavarian)</p>
                <p className="heading-5 text-brand-600 mt-1 tabular-nums">
                  {result.german.toFixed(2)}
                </p>
              </div>
              <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
                <p className="caption-4 text-muted-foreground">Percentage</p>
                <p className="heading-5 mt-1 tabular-nums">{result.percent}%</p>
              </div>
              <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
                <p className="caption-4 text-muted-foreground">5.0 Scale</p>
                <p className="heading-5 mt-1 tabular-nums">{result.gpa5.toFixed(2)}</p>
              </div>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border/70 px-4 py-3 text-sm">
              <span className="text-muted-foreground">{result.note}</span>
              <Badge tone="brand">{result.ukHonours}</Badge>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}

function EnglishConverterCard() {
  const { t } = useI18n()
  const [exam, setExam] = useState<EnglishExam>('IELTS')
  const [score, setScore] = useState('7.0')

  const numeric = Number(score)
  const matched =
    score.trim() !== '' && Number.isFinite(numeric)
      ? matchEnglishBand(exam, numeric)
      : null

  return (
    <Card>
      <CardHeader className="gap-2">
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
            <TranslateIcon weight="duotone" className="size-6" aria-hidden />
          </span>
          <div>
            <CardTitle>{t('toolkit.englishTitle')}</CardTitle>
            <CardDescription>
              Quick reference comparing IELTS, TOEFL iBT, PTE Academic, and
              Duolingo English Test bands.
            </CardDescription>
          </div>
        </div>
      </CardHeader>
      <CardContent className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField id="english-exam" label="Test taken">
            <Select
              id="english-exam"
              value={exam}
              onChange={(event) => {
                const next = event.target.value as EnglishExam
                setExam(next)
                setScore(
                  next === 'IELTS'
                    ? '7.0'
                    : next === 'TOEFL'
                      ? '96'
                      : next === 'PTE'
                        ? '68'
                        : '125',
                )
              }}
            >
              <option value="IELTS">IELTS Academic (0–9.0)</option>
              <option value="TOEFL">TOEFL iBT (0–120)</option>
              <option value="PTE">PTE Academic (10–90)</option>
              <option value="DUOLINGO">Duolingo DET (10–160)</option>
            </Select>
          </FormField>

          <FormField id="english-score" label="Your score">
            <Input
              id="english-score"
              type="number"
              step={exam === 'IELTS' ? '0.5' : '1'}
              inputMode="decimal"
              value={score}
              onChange={(event) => setScore(event.target.value)}
            />
          </FormField>
        </div>

        {matched ? (
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
              <p className="caption-4 text-muted-foreground">IELTS</p>
              <p className="heading-5 mt-1 tabular-nums">{matched.ielts.toFixed(1)}</p>
            </div>
            <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
              <p className="caption-4 text-muted-foreground">TOEFL iBT</p>
              <p className="heading-5 mt-1 tabular-nums">{matched.toefl}</p>
            </div>
            <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
              <p className="caption-4 text-muted-foreground">PTE</p>
              <p className="heading-5 mt-1 tabular-nums">{matched.pte}</p>
            </div>
            <div className="bg-sand-50 rounded-xl border border-border/70 p-3.5">
              <p className="caption-4 text-muted-foreground">Duolingo</p>
              <p className="heading-5 mt-1 tabular-nums">{matched.duolingo}</p>
            </div>
            <div className="bg-brand-50 border-brand-200/70 rounded-xl border p-3.5">
              <p className="caption-4 text-brand-700">CEFR Level</p>
              <p className="heading-5 text-brand-600 mt-1">{matched.cefr}</p>
              <p className="caption-5 text-muted-foreground">{matched.label}</p>
            </div>
          </div>
        ) : null}

        <div className="overflow-x-auto">
          <table className="w-full border-collapse text-left text-xs">
            <thead>
              <tr className="border-b border-border/80 text-muted-foreground">
                <th className="py-2 pr-3 font-semibold">IELTS</th>
                <th className="py-2 pr-3 font-semibold">TOEFL</th>
                <th className="py-2 pr-3 font-semibold">PTE</th>
                <th className="py-2 pr-3 font-semibold">Duolingo</th>
                <th className="py-2 font-semibold">CEFR</th>
              </tr>
            </thead>
            <tbody>
              {ENGLISH_CONCORDANCE.map((row) => (
                <tr
                  key={row.ielts}
                  className={
                    matched?.ielts === row.ielts
                      ? 'bg-brand-50/70 font-semibold'
                      : 'border-b border-border/40'
                  }
                >
                  <td className="py-1.5 pr-3 tabular-nums">{row.ielts.toFixed(1)}</td>
                  <td className="py-1.5 pr-3 tabular-nums">{row.toefl}</td>
                  <td className="py-1.5 pr-3 tabular-nums">{row.pte}</td>
                  <td className="py-1.5 pr-3 tabular-nums">{row.duolingo}</td>
                  <td className="py-1.5">{row.cefr}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </CardContent>
    </Card>
  )
}

function CurrencyConverterCard() {
  const { t } = useI18n()
  const [amount, setAmount] = useState('1000')
  const [from, setFrom] = useState('USD')
  const [to, setTo] = useState('BDT')
  const [rates, setRates] = useState<Record<string, number>>(FALLBACK_USD_RATES)
  const [sourceDate, setSourceDate] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    fetch('https://api.frankfurter.app/latest?from=USD')
      .then((res) => (res.ok ? res.json() : null))
      .then((data: { date?: string; rates?: Record<string, number> } | null) => {
        if (!active || !data?.rates) {
          return
        }
        setRates({ ...FALLBACK_USD_RATES, USD: 1, ...data.rates })
        setSourceDate(data.date ?? null)
      })
      .catch(() => {
        // Stay gracefully on fallback rates offline.
      })

    return () => {
      active = false
    }
  }, [])

  const numeric = Number(amount)
  const fromRate = rates[from] ?? 1
  const toRate = rates[to] ?? 1
  const converted =
    amount.trim() !== '' && Number.isFinite(numeric)
      ? (numeric / fromRate) * toRate
      : null
  const unitRate = (1 / fromRate) * toRate

  const usesFallback =
    sourceDate === null || from === 'BDT' || to === 'BDT' || from === 'MYR' || to === 'MYR'

  return (
    <Card>
      <CardHeader className="gap-2">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
              <CurrencyCircleDollarIcon
                weight="duotone"
                className="size-6"
                aria-hidden
              />
            </span>
            <div>
              <CardTitle>{t('toolkit.currencyTitle')}</CardTitle>
              <CardDescription>
                Compare tuition, scholarships, and living costs using free
                European Central Bank rates via Frankfurter.
              </CardDescription>
            </div>
          </div>
          <Badge tone={sourceDate && !usesFallback ? 'success' : 'neutral'}>
            {sourceDate && !usesFallback
              ? `Live ECB · ${sourceDate}`
              : 'Reference estimate'}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-[1fr_1fr_auto_1fr] sm:items-end">
          <FormField id="currency-amount" label="Amount">
            <Input
              id="currency-amount"
              type="number"
              min="0"
              step="any"
              inputMode="decimal"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
            />
          </FormField>

          <FormField id="currency-from" label="From">
            <Select
              id="currency-from"
              value={from}
              onChange={(event) => setFrom(event.target.value)}
            >
              {SUPPORTED_CURRENCIES.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code} — {c.name}
                </option>
              ))}
            </Select>
          </FormField>

          <Button
            type="button"
            variant="outline"
            size="icon"
            aria-label="Swap currencies"
            onClick={() => {
              setFrom(to)
              setTo(from)
            }}
          >
            <ArrowsLeftRightIcon className="size-4" aria-hidden />
          </Button>

          <FormField id="currency-to" label="To">
            <Select
              id="currency-to"
              value={to}
              onChange={(event) => setTo(event.target.value)}
            >
              {SUPPORTED_CURRENCIES.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code} — {c.name}
                </option>
              ))}
            </Select>
          </FormField>
        </div>

        {converted !== null ? (
          <div className="bg-sand-50 flex flex-wrap items-baseline justify-between gap-2 rounded-xl border border-border/70 p-4">
            <p className="heading-3 tabular-nums">
              {converted.toLocaleString(undefined, {
                maximumFractionDigits: to === 'JPY' || to === 'KRW' ? 0 : 2,
              })}{' '}
              <span className="text-muted-foreground text-lg font-medium">
                {to}
              </span>
            </p>
            <p className="caption-2 text-muted-foreground tabular-nums">
              1 {from} ≈ {unitRate.toFixed(4)} {to}
            </p>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}

export function ToolkitPage() {
  const { t } = useI18n()

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-5xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <div className="flex items-center gap-2">
            <Badge tone="brand">
              <CalculatorIcon weight="duotone" className="size-3.5" aria-hidden />
              {t('toolkit.badge')}
            </Badge>
          </div>
          <h1 className="heading-4 text-balance">
            {t('toolkit.title')}
          </h1>
          <p className="body-3 text-muted-foreground">
            {t('toolkit.subtitle')}
          </p>
        </header>

        <div className="space-y-6">
          <GpaConverterCard />
          <EnglishConverterCard />
          <CurrencyConverterCard />
        </div>
      </section>
    </main>
  )
}
