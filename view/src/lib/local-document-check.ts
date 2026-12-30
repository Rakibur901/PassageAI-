import { MAX_DOCUMENT_BYTES } from '@/lib/document-options'

export type DetectedMimeType = 'application/pdf' | 'image/jpeg' | 'image/png'

export interface LocalPreflightResult {
  fileName: string
  contentType: DetectedMimeType
  sizeBytes: number
  sha256: string | null
  dimensions: { width: number; height: number } | null
  warnings: string[]
}

const FIVE_MB = 5 * 1024 * 1024

function detectMagicType(header: Uint8Array): DetectedMimeType | null {
  if (
    header.length >= 4 &&
    header[0] === 0x25 &&
    header[1] === 0x50 &&
    header[2] === 0x44 &&
    header[3] === 0x46
  ) {
    return 'application/pdf'
  }
  if (
    header.length >= 3 &&
    header[0] === 0xff &&
    header[1] === 0xd8 &&
    header[2] === 0xff
  ) {
    return 'image/jpeg'
  }
  if (
    header.length >= 8 &&
    header[0] === 0x89 &&
    header[1] === 0x50 &&
    header[2] === 0x4e &&
    header[3] === 0x47 &&
    header[4] === 0x0d &&
    header[5] === 0x0a &&
    header[6] === 0x1a &&
    header[7] === 0x0a
  ) {
    return 'image/png'
  }
  return null
}

async function computeSha256Hex(buffer: ArrayBuffer): Promise<string | null> {
  if (typeof crypto === 'undefined' || !crypto.subtle) {
    return null
  }
  const digest = await crypto.subtle.digest('SHA-256', buffer)
  return Array.from(new Uint8Array(digest))
    .map((byte) => byte.toString(16).padStart(2, '0'))
    .join('')
}

async function readImageDimensions(
  file: File,
): Promise<{ width: number; height: number } | null> {
  if (typeof createImageBitmap !== 'function') {
    return null
  }
  try {
    const bitmap = await createImageBitmap(file)
    const size = { width: bitmap.width, height: bitmap.height }
    bitmap.close()
    return size
  } catch {
    return null
  }
}

/**
 * Inspects a file 100% locally inside the user's browser—never transmitting
 * a single byte over the network.
 */
export async function inspectFileLocally(
  file: File,
): Promise<LocalPreflightResult> {
  if (file.size <= 0) {
    throw new Error('The selected file is empty.')
  }
  if (file.size > MAX_DOCUMENT_BYTES) {
    throw new Error('The file must be 10 MB or smaller.')
  }

  const buffer = await file.arrayBuffer()
  const header = new Uint8Array(buffer, 0, Math.min(8, buffer.byteLength))
  const detected = detectMagicType(header)
  if (!detected) {
    throw new Error(
      'File signature did not match PDF, JPEG, or PNG. Check that the file is not corrupted or renamed.',
    )
  }

  const warnings: string[] = []
  if (file.size > FIVE_MB) {
    warnings.push(
      'Over 5 MB — many embassy and university portals cap uploads at 5 MB.',
    )
  }

  let dimensions: { width: number; height: number } | null = null
  if (detected.startsWith('image/')) {
    dimensions = await readImageDimensions(file)
    if (dimensions && (dimensions.width < 600 || dimensions.height < 600)) {
      warnings.push(
        `Low image resolution (${dimensions.width}×${dimensions.height}px) — scans and visa photos should usually be at least 600×600px.`,
      )
    }
  }

  const sha256 = await computeSha256Hex(buffer)

  return {
    fileName: file.name,
    contentType: detected,
    sizeBytes: file.size,
    sha256,
    dimensions,
    warnings,
  }
}
