import type {
  LanguageTestType,
  StandardizedTestType,
} from '@/types/applicant'

export interface ParsedScoreResult {
  rawTextPreview: string
  languageTest?: {
    testType: LanguageTestType
    overallScore: number
    testDate: string | null
    confidenceLabel: string
  }
  standardizedTest?: {
    testType: StandardizedTestType
    totalScore: number
    verbalScore: number | null
    quantScore: number | null
    writingScore: number | null
    testDate: string | null
    confidenceLabel: string
  }
  gpa?: {
    value: number
    scale: number
  }
}

const MONTH_MAP: Record<string, string> = {
  jan: '01',
  january: '01',
  feb: '02',
  february: '02',
  mar: '03',
  march: '03',
  apr: '04',
  april: '04',
  may: '05',
  jun: '06',
  june: '06',
  jul: '07',
  july: '07',
  aug: '08',
  august: '08',
  sep: '09',
  sept: '09',
  september: '09',
  oct: '10',
  october: '10',
  nov: '11',
  november: '11',
  dec: '12',
  december: '12',
}

function normalizeDate(text: string): string | null {
  const iso = text.match(/\b(20[12]\d)[-/](0[1-9]|1[0-2])[-/](0[1-9]|[12]\d|3[01])\b/)
  if (iso) {
    return `${iso[1]}-${iso[2]}-${iso[3]}`
  }

  const dmy = text.match(/\b(0?[1-9]|[12]\d|3[01])[\s./-]+([A-Za-z]{3,9})[\s.,/-]+(20[12]\d)\b/)
  if (dmy) {
    const month = MONTH_MAP[dmy[2].toLowerCase()]
    if (month) {
      return `${dmy[3]}-${month}-${String(Number(dmy[1])).padStart(2, '0')}`
    }
  }

  const mdy = text.match(/\b([A-Za-z]{3,9})\s+(0?[1-9]|[12]\d|3[01]),?\s+(20[12]\d)\b/)
  if (mdy) {
    const month = MONTH_MAP[mdy[1].toLowerCase()]
    if (month) {
      return `${mdy[3]}-${month}-${String(Number(mdy[2])).padStart(2, '0')}`
    }
  }

  return null
}

function inRange(value: number, min: number, max: number): boolean {
  return Number.isFinite(value) && value >= min && value <= max
}

/**
 * Pure regex/heuristic extractor for common official score reports.
 * Runs 100% locally in the browser so PDFs/images never leave the device.
 */
export function parseScoreText(rawText: string): ParsedScoreResult {
  const cleaned = rawText.replace(/\s+/g, ' ').trim()
  const detectedDate = normalizeDate(cleaned)
  const result: ParsedScoreResult = {
    rawTextPreview: cleaned.slice(0, 320),
  }

  // --- Language Tests ---
  if (/\bielts\b/i.test(cleaned)) {
    const m =
      cleaned.match(/overall(?:\s+band)?(?:\s+score)?\s*[:=-]?\s*([0-9](?:\.[05])?)\b/i) ??
      cleaned.match(/band\s*[:=-]?\s*([0-9](?:\.[05])?)\b/i)
    if (m) {
      const score = Number(m[1])
      if (inRange(score, 1, 9)) {
        result.languageTest = {
          testType: 'IELTS',
          overallScore: score,
          testDate: detectedDate,
          confidenceLabel: 'Detected from IELTS keywords',
        }
      }
    }
  } else if (/\btoefl\b/i.test(cleaned)) {
    const m =
      cleaned.match(/total(?:\s+score)?\s*[:=-]?\s*(\d{2,3})\b/i) ??
      cleaned.match(/toefl(?:\s+ibt)?\s*[:=-]?\s*(\d{2,3})\b/i)
    if (m) {
      const score = Number(m[1])
      if (inRange(score, 0, 120)) {
        result.languageTest = {
          testType: 'TOEFL',
          overallScore: score,
          testDate: detectedDate,
          confidenceLabel: 'Detected from TOEFL keywords',
        }
      }
    }
  } else if (/\bpte\b|pearson\s+test/i.test(cleaned)) {
    const m =
      cleaned.match(/overall(?:\s+score)?\s*[:=-]?\s*(\d{2})\b/i) ??
      cleaned.match(/pte(?:\s+academic)?\s*[:=-]?\s*(\d{2})\b/i)
    if (m) {
      const score = Number(m[1])
      if (inRange(score, 10, 90)) {
        result.languageTest = {
          testType: 'PTE',
          overallScore: score,
          testDate: detectedDate,
          confidenceLabel: 'Detected from PTE keywords',
        }
      }
    }
  } else if (/\bduolingo\b|\bdet\b/i.test(cleaned)) {
    const m =
      cleaned.match(/overall(?:\s+score)?\s*[:=-]?\s*(\d{2,3})\b/i) ??
      cleaned.match(/score\s*[:=-]?\s*(\d{2,3})\b/i)
    if (m) {
      const score = Number(m[1])
      if (inRange(score, 10, 160)) {
        result.languageTest = {
          testType: 'DUOLINGO',
          overallScore: score,
          testDate: detectedDate,
          confidenceLabel: 'Detected from Duolingo keywords',
        }
      }
    }
  }

  // --- Standardized Tests ---
  if (/\bgre\b/i.test(cleaned)) {
    const verbalMatch = cleaned.match(/verbal(?:\s+reasoning)?\s*[:=-]?\s*(1[3-7]\d)\b/i)
    const quantMatch = cleaned.match(/quantitative(?:\s+reasoning)?|quant\s*[:=-]?\s*(1[3-7]\d)\b/i)
    const quantAlt = cleaned.match(/quant(?:itative)?(?:\s+reasoning)?\s*[:=-]?\s*(1[3-7]\d)\b/i)
    const awMatch = cleaned.match(/analytical\s+writing(?:\s+score)?\s*[:=-]?\s*([0-6](?:\.[05])?)\b/i)
    const totalMatch = cleaned.match(/total(?:\s+score)?\s*[:=-]?\s*(2[6-9]\d|3[0-4]\d)\b/i)

    const verbal = verbalMatch ? Number(verbalMatch[1]) : null
    const quant = quantAlt ? Number(quantAlt[1]) : quantMatch && quantMatch[1] ? Number(quantMatch[1]) : null
    const aw = awMatch ? Number(awMatch[1]) : null
    const computedTotal =
      verbal !== null && quant !== null
        ? verbal + quant
        : totalMatch
          ? Number(totalMatch[1])
          : null

    if (computedTotal !== null && inRange(computedTotal, 260, 340)) {
      result.standardizedTest = {
        testType: 'GRE',
        totalScore: computedTotal,
        verbalScore: verbal !== null && inRange(verbal, 130, 170) ? verbal : null,
        quantScore: quant !== null && inRange(quant, 130, 170) ? quant : null,
        writingScore: aw !== null && inRange(aw, 0, 6) ? aw : null,
        testDate: detectedDate,
        confidenceLabel: 'Detected from GRE keywords',
      }
    }
  } else if (/\bsat\b/i.test(cleaned)) {
    const totalMatch = cleaned.match(/(?:total(?:\s+score)?|sat)\s*[:=-]?\s*([4-9]\d{2}|1[0-5]\d{2}|1600)\b/i)
    const rwMatch = cleaned.match(/(?:reading\s*(?:and|&)\s*writing|evidence-based|ebrw|r&w)\s*[:=-]?\s*([2-7]\d{2}|800)\b/i)
    const mathMatch = cleaned.match(/math(?:ematics)?\s*[:=-]?\s*([2-7]\d{2}|800)\b/i)

    const verbal = rwMatch ? Number(rwMatch[1]) : null
    const quant = mathMatch ? Number(mathMatch[1]) : null
    const total =
      totalMatch
        ? Number(totalMatch[1])
        : verbal !== null && quant !== null
          ? verbal + quant
          : null

    if (total !== null && inRange(total, 400, 1600)) {
      result.standardizedTest = {
        testType: 'SAT',
        totalScore: total,
        verbalScore: verbal !== null && inRange(verbal, 200, 800) ? verbal : null,
        quantScore: quant !== null && inRange(quant, 200, 800) ? quant : null,
        writingScore: null,
        testDate: detectedDate,
        confidenceLabel: 'Detected from SAT keywords',
      }
    }
  } else if (/\bgmat\b/i.test(cleaned)) {
    const totalMatch = cleaned.match(/(?:total(?:\s+score)?|gmat(?:\s+focus)?)\s*[:=-]?\s*([2-7]\d{2}|80[05])\b/i)
    if (totalMatch) {
      const total = Number(totalMatch[1])
      if (inRange(total, 205, 805)) {
        result.standardizedTest = {
          testType: 'GMAT',
          totalScore: total,
          verbalScore: null,
          quantScore: null,
          writingScore: null,
          testDate: detectedDate,
          confidenceLabel: 'Detected from GMAT keywords',
        }
      }
    }
  } else if (/\bact\b/i.test(cleaned)) {
    const m = cleaned.match(/(?:composite|act)(?:\s+score)?\s*[:=-]?\s*([1-9]|[12]\d|3[0-6])\b/i)
    if (m) {
      const total = Number(m[1])
      if (inRange(total, 1, 36)) {
        result.standardizedTest = {
          testType: 'ACT',
          totalScore: total,
          verbalScore: null,
          quantScore: null,
          writingScore: null,
          testDate: detectedDate,
          confidenceLabel: 'Detected from ACT keywords',
        }
      }
    }
  }

  // --- GPA / CGPA ---
  const gpaMatch = cleaned.match(/\b(?:c?gpa)\s*[:=-]?\s*([0-9](?:\.\d{1,2})?)(?:\s*\/\s*(4(?:\.0+)?|5(?:\.0+)?|10(?:\.0+)?))?/i)
  if (gpaMatch) {
    const value = Number(gpaMatch[1])
    const scale = gpaMatch[2] ? Number(gpaMatch[2]) : value <= 4 ? 4 : value <= 5 ? 5 : 10
    if (Number.isFinite(value) && value > 0 && value <= scale) {
      result.gpa = { value, scale }
    }
  }

  return result
}

async function runImageOcr(
  source: File | HTMLCanvasElement,
  onProgress: (pct: number, stage: string) => void,
): Promise<string> {
  onProgress(15, 'Loading local OCR engine…')
  const { createWorker } = await import('tesseract.js')
  const worker = await createWorker('eng', 1, {
    logger: (msg: { status?: string; progress?: number }) => {
      if (msg.status === 'recognizing text' && typeof msg.progress === 'number') {
        onProgress(25 + Math.round(msg.progress * 70), 'Reading text locally…')
      }
    },
  })
  try {
    const output = await worker.recognize(source)
    return output.data.text ?? ''
  } finally {
    await worker.terminate()
  }
}

async function extractPdfText(
  file: File,
  onProgress: (pct: number, stage: string) => void,
): Promise<string> {
  onProgress(10, 'Opening PDF locally…')
  const pdfjs = await import('pdfjs-dist')
  const workerModule = await import('pdfjs-dist/build/pdf.worker.min.mjs?url')
  pdfjs.GlobalWorkerOptions.workerSrc = workerModule.default

  const buffer = await file.arrayBuffer()
  const doc = await pdfjs.getDocument({ data: buffer }).promise
  const pagesToRead = Math.min(doc.numPages, 2)
  let combined = ''

  for (let i = 1; i <= pagesToRead; i += 1) {
    const page = await doc.getPage(i)
    const content = await page.getTextContent()
    const line = content.items
      .map((item) => ('str' in item ? item.str : ''))
      .join(' ')
    combined += `${line}\n`
  }

  if (combined.trim().length >= 25) {
    onProgress(100, 'Text extracted from PDF')
    return combined
  }

  // Fallback for scanned PDFs: render page 1 to a canvas and OCR locally.
  onProgress(20, 'Scanned PDF detected — rendering locally for OCR…')
  const page = await doc.getPage(1)
  const viewport = page.getViewport({ scale: 1.8 })
  const canvas = document.createElement('canvas')
  canvas.width = Math.ceil(viewport.width)
  canvas.height = Math.ceil(viewport.height)
  const ctx = canvas.getContext('2d')
  if (!ctx) {
    return combined
  }
  await page.render({ canvasContext: ctx, viewport, canvas }).promise
  return runImageOcr(canvas, onProgress)
}

/**
 * Extracts text from a PDF, image, or text file strictly inside the browser.
 * Never uploads the file over the network.
 */
export async function extractScoreReportLocally(
  file: File,
  onProgress: (pct: number, stage: string) => void,
): Promise<ParsedScoreResult> {
  let text = ''
  if (file.type === 'text/plain' || file.name.toLowerCase().endsWith('.txt')) {
    onProgress(50, 'Reading text file…')
    text = await file.text()
  } else if (
    file.type === 'application/pdf' ||
    file.name.toLowerCase().endsWith('.pdf')
  ) {
    text = await extractPdfText(file, onProgress)
  } else if (file.type.startsWith('image/')) {
    text = await runImageOcr(file, onProgress)
  } else {
    throw new Error('Unsupported file type. Use PDF, PNG, JPG, WEBP, or TXT.')
  }

  onProgress(100, 'Done')
  return parseScoreText(text)
}
