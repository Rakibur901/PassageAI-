import {
  CalendarBlankIcon,
  CheckCircleIcon,
  CircleIcon,
  ClockIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'

import type { EditableTaskStatus } from '@/api/applications'
import { Badge } from '@/components/ui/badge'
import { Select } from '@/components/ui/select'
import {
  priorityLabel,
  priorityTone,
  taskCategoryLabel,
  taskStatusLabel,
  taskStatusTone,
} from '@/lib/application-options'
import { formatDate } from '@/lib/format'
import type { TaskRecord } from '@/types/application'

const EDITABLE_STATUSES: EditableTaskStatus[] = ['TODO', 'IN_PROGRESS', 'DONE']

interface TimelineTaskListProps {
  tasks: TaskRecord[]
  /** When provided, each task renders a status control instead of a badge. */
  onStatusChange?: (taskId: string, status: EditableTaskStatus) => void
  updatingTaskId?: string | null
}

function editableStatus(task: TaskRecord): EditableTaskStatus {
  return task.status === 'OVERDUE' ? 'TODO' : task.status
}

function TaskStatusIcon({ task }: { task: TaskRecord }) {
  if (task.status === 'DONE') {
    return <CheckCircleIcon className="text-success size-5" weight="fill" aria-hidden />
  }
  if (task.overdue || task.status === 'OVERDUE') {
    return <WarningCircleIcon className="text-destructive size-5" weight="fill" aria-hidden />
  }
  if (task.status === 'IN_PROGRESS') {
    return <ClockIcon className="text-brand-600 size-5" weight="fill" aria-hidden />
  }
  return <CircleIcon className="text-muted-foreground size-5" aria-hidden />
}

export function TimelineTaskList({
  tasks,
  onStatusChange,
  updatingTaskId,
}: TimelineTaskListProps) {
  return (
    <ol className="space-y-2">
      {tasks.map((task) => (
        <li
          key={task.id}
          className="bg-card flex items-start gap-3 rounded-xl border border-border/80 p-4"
        >
          <span className="mt-0.5 flex size-6 shrink-0 items-center justify-center">
            <TaskStatusIcon task={task} />
          </span>

          <div className="min-w-0 flex-1 space-y-2">
            <div className="space-y-1">
              <p className="title-3">{task.title}</p>
              {task.description ? (
                <p className="caption-2 text-muted-foreground">
                  {task.description}
                </p>
              ) : null}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <Badge tone={task.overdue ? 'warning' : 'neutral'}>
                <CalendarBlankIcon className="size-3.5" aria-hidden />
                Due <time dateTime={task.dueDate}>{formatDate(task.dueDate)}</time>
              </Badge>
              <Badge tone="neutral">{taskCategoryLabel(task.category)}</Badge>
              <Badge tone={priorityTone(task.priority)}>
                {priorityLabel(task.priority)}
              </Badge>
              {onStatusChange ? (
                <label className="flex items-center gap-2">
                  <span className="sr-only">Status for {task.title}</span>
                  <Select
                    className="h-8 w-36 py-0"
                    value={editableStatus(task)}
                    disabled={updatingTaskId === task.id}
                    onChange={(event) =>
                      onStatusChange(
                        task.id,
                        event.target.value as EditableTaskStatus,
                      )
                    }
                  >
                    {EDITABLE_STATUSES.map((status) => (
                      <option key={status} value={status}>
                        {taskStatusLabel(status)}
                      </option>
                    ))}
                  </Select>
                </label>
              ) : (
                <Badge tone={taskStatusTone(task.status)}>
                  {taskStatusLabel(task.status)}
                </Badge>
              )}
            </div>
          </div>
        </li>
      ))}
    </ol>
  )
}
