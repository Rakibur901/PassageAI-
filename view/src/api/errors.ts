import axios from 'axios'

import type { ApiError } from '@/types/api'

export function getApiError(error: unknown): ApiError | null {
  if (axios.isAxiosError<ApiError>(error)) {
    return error.response?.data ?? null
  }
  return null
}

export function getApiErrorMessage(
  error: unknown,
  fallback = 'Something went wrong. Please try again.',
): string {
  return getApiError(error)?.message ?? fallback
}

export function getApiFieldErrors(error: unknown): Record<string, string> {
  return getApiError(error)?.fieldErrors ?? {}
}

export function isNotFoundError(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 404
}
