import {
  CaretLeftIcon,
  CaretRightIcon,
  PencilSimpleIcon,
  TrashIcon,
} from '@phosphor-icons/react'

import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import type { ResourceConfig } from '@/components/admin/resource-config'
import type { ReferenceRecord } from '@/types/reference'

interface AdminResourceTableProps {
  config: ResourceConfig
  rows: ReferenceRecord[]
  isLoading: boolean
  error: string | null
  page: number
  totalPages: number
  totalItems: number
  onRetry: () => void
  onCreate: () => void
  onEdit: (row: ReferenceRecord) => void
  onDelete: (row: ReferenceRecord) => void
  onPageChange: (page: number) => void
}

function rowLabel(row: ReferenceRecord): string {
  const label = row.name ?? row.title ?? row.country ?? row.id
  return String(label)
}

function firstItem(page: number, size: number, totalItems: number): number {
  return totalItems === 0 ? 0 : page * size + 1
}

function lastItem(page: number, size: number, totalItems: number): number {
  return Math.min((page + 1) * size, totalItems)
}

export function AdminResourceTable({
  config,
  rows,
  isLoading,
  error,
  page,
  totalPages,
  totalItems,
  onRetry,
  onCreate,
  onEdit,
  onDelete,
  onPageChange,
}: AdminResourceTableProps) {
  if (error) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{error}</Alert>
        <Button variant="outline" onClick={onRetry}>
          Try again
        </Button>
      </div>
    )
  }

  if (!isLoading && rows.length === 0) {
    return (
      <EmptyState
        icon={<config.icon className="size-5" />}
        title={`No ${config.label.toLowerCase()} yet`}
        description={`Add the first ${config.singular} so applicants can find it.`}
        action={
          <Button onClick={onCreate}>Add {config.singular}</Button>
        }
      />
    )
  }

  return (
    <div className="overflow-hidden rounded-xl border border-border/80 bg-card shadow-[0_1px_2px_rgb(0_0_0/0.04),0_8px_24px_-12px_rgb(23_20_60/0.10)]">
      <div className="overflow-x-auto">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-sand-50">
            <tr>
              {config.columns.map((column) => (
                <th
                  key={column.key}
                  scope="col"
                  className="caption-3 text-muted-foreground px-4 py-3 font-semibold"
                >
                  {column.label}
                </th>
              ))}
              <th scope="col" className="caption-3 text-muted-foreground px-4 py-3 text-right font-semibold">
                Actions
              </th>
            </tr>
          </thead>
          <tbody>
            {isLoading
              ? Array.from({ length: 5 }).map((_, index) => (
                  <tr key={index} className="border-t border-border/70">
                    {config.columns.map((column) => (
                      <td key={column.key} className="px-4 py-3.5">
                        <Skeleton className="h-4 w-24" />
                      </td>
                    ))}
                    <td className="px-4 py-3.5">
                      <Skeleton className="ml-auto h-8 w-16 rounded-lg" />
                    </td>
                  </tr>
                ))
              : rows.map((row) => (
                  <tr
                    key={String(row.id)}
                    className="border-t border-border/70 transition-colors duration-200 hover:bg-sand-50/60"
                  >
                    {config.columns.map((column) => (
                      <td key={column.key} className="px-4 py-3.5 align-middle">
                        {column.render
                          ? column.render(row)
                          : String(row[column.key] ?? '—')}
                      </td>
                    ))}
                    <td className="px-4 py-3.5">
                      <div className="flex items-center justify-end gap-1">
                        <Button
                          variant="ghost"
                          size="icon-sm"
                          aria-label={`Edit ${rowLabel(row)}`}
                          onClick={() => onEdit(row)}
                        >
                          <PencilSimpleIcon className="size-4" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon-sm"
                          aria-label={`Delete ${rowLabel(row)}`}
                          className="text-destructive hover:bg-destructive/5 hover:text-destructive"
                          onClick={() => onDelete(row)}
                        >
                          <TrashIcon className="size-4" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
          </tbody>
        </table>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 px-4 py-3">
        <p className="caption-2 text-muted-foreground">
          {isLoading
            ? 'Loading…'
            : `Showing ${firstItem(page, 20, totalItems)}–${lastItem(page, 20, totalItems)} of ${totalItems}`}
        </p>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            disabled={isLoading || page <= 0}
            onClick={() => onPageChange(page - 1)}
          >
            <CaretLeftIcon className="size-4" />
            Previous
          </Button>
          <span className="caption-2 text-muted-foreground tabular-nums">
            Page {totalPages === 0 ? 1 : page + 1} of {Math.max(totalPages, 1)}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={isLoading || page + 1 >= totalPages}
            onClick={() => onPageChange(page + 1)}
          >
            Next
            <CaretRightIcon className="size-4" />
          </Button>
        </div>
      </div>
    </div>
  )
}
