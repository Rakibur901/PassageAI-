/** Stable pagination envelope, mirrors `PageResponse` on the backend. */
export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
  first: boolean
  last: boolean
}
