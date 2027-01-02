/**
 * Pure client-side speech delivery analyzer for Mock Visa Interviews ($0 cost).
 * Measures word count, filler words, speaking pace (WPM), and answer conciseness.
 */

export interface SpeechMetrics {
  wordCount: number
  elapsedSeconds: number
  wpm: number | null
  paceLabel: 'Ideal pace' | 'Too fast' | 'Too slow' | null
  paceTone: 'success' | 'warning' | 'neutral'
  fillerCount: number
  topFillers: Array<{ word: string; count: number }>
  lengthHint: string
  lengthTone: 'success' | 'warning' | 'neutral'
}

const FILLER_PATTERNS: ReadonlyArray<{ label: string; regex: RegExp }> = [
  { label: 'um', regex: /\bum+\b/gi },
  { label: 'uh', regex: /\buh+\b/gi },
  { label: 'er', regex: /\ber+\b/gi },
  { label: 'like', regex: /\blike\b/gi },
  { label: 'basically', regex: /\bbasically\b/gi },
  { label: 'actually', regex: /\bactually\b/gi },
  { label: 'literally', regex: /\bliterally\b/gi },
  { label: 'you know', regex: /\byou\s+know\b/gi },
  { label: 'kind of', regex: /\bkind\s+of\b/gi },
  { label: 'sort of', regex: /\bsort\s+of\b/gi },
]

export function analyzeSpeechAnswer(
  text: string,
  elapsedSeconds = 0,
): SpeechMetrics {
  const cleaned = text.trim()
  const words = cleaned ? cleaned.split(/\s+/).filter(Boolean) : []
  const wordCount = words.length

  const fillerHits: Array<{ word: string; count: number }> = []
  let fillerCount = 0
  if (cleaned) {
    for (const pattern of FILLER_PATTERNS) {
      const matches = cleaned.match(pattern.regex)
      if (matches && matches.length > 0) {
        fillerCount += matches.length
        fillerHits.push({ word: pattern.label, count: matches.length })
      }
    }
    fillerHits.sort((a, b) => b.count - a.count)
  }

  let wpm: number | null = null
  let paceLabel: SpeechMetrics['paceLabel'] = null
  let paceTone: SpeechMetrics['paceTone'] = 'neutral'
  if (wordCount >= 6 && elapsedSeconds >= 3) {
    wpm = Math.round((wordCount / elapsedSeconds) * 60)
    if (wpm > 165) {
      paceLabel = 'Too fast'
      paceTone = 'warning'
    } else if (wpm < 100) {
      paceLabel = 'Too slow'
      paceTone = 'warning'
    } else {
      paceLabel = 'Ideal pace'
      paceTone = 'success'
    }
  }

  let lengthHint = 'Start speaking or typing your answer'
  let lengthTone: SpeechMetrics['lengthTone'] = 'neutral'
  if (wordCount > 0 && wordCount < 25) {
    lengthHint = 'Brief — add one concrete detail or figure'
    lengthTone = 'warning'
  } else if (wordCount >= 25 && wordCount <= 140) {
    lengthHint = 'Strong length for an embassy answer'
    lengthTone = 'success'
  } else if (wordCount > 140) {
    lengthHint = 'Long answer — trim to stay under 60 seconds'
    lengthTone = 'warning'
  }

  return {
    wordCount,
    elapsedSeconds,
    wpm,
    paceLabel,
    paceTone,
    fillerCount,
    topFillers: fillerHits.slice(0, 3),
    lengthHint,
    lengthTone,
  }
}

export function formatDuration(seconds: number): string {
  const s = Math.max(0, Math.floor(seconds))
  const m = Math.floor(s / 60)
  const rem = s % 60
  return m > 0 ? `${m}m ${String(rem).padStart(2, '0')}s` : `${rem}s`
}
