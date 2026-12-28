import { Button } from '@/components/ui/button'

interface PagerProps {
  page: number
  totalPages: number
  onPageChange: (page: number) => void
}

/** Previous and next controls. Renders nothing when everything fits on a page. */
export function Pager({ page, totalPages, onPageChange }: PagerProps) {
  if (totalPages <= 1) {
    return null
  }
  return (
    <div className="flex items-center justify-between gap-3">
      <p className="caption-2 text-muted-foreground">
        Page {page + 1} of {totalPages}
      </p>
      <div className="flex gap-2">
        <Button
          variant="outline"
          size="sm"
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          Previous
        </Button>
        <Button
          variant="outline"
          size="sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next
        </Button>
      </div>
    </div>
  )
}
