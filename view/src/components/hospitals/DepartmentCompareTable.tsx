import type { Department } from '@/types/hospital'

export function DepartmentCompareTable({
  departments,
}: {
  departments: Department[]
}) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[560px] border-collapse text-left">
        <thead>
          <tr>
            <th
              scope="col"
              className="caption-3 text-muted-foreground bg-sand-50 sticky left-0 w-36 px-3 py-3"
            >
              Metric
            </th>
            {departments.map((department) => (
              <th
                key={department.id}
                scope="col"
                className="title-4 bg-sand-50 min-w-44 px-3 py-3"
              >
                {department.name}
                <span className="caption-3 text-muted-foreground block font-normal">
                  {department.hospitalName}
                </span>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          <tr className="border-t border-border/70">
            <th
              scope="row"
              className="caption-2 text-muted-foreground sticky left-0 bg-card px-3 py-3 font-normal"
            >
              Description
            </th>
            {departments.map((department) => (
              <td
                key={department.id}
                className="body-5 px-3 py-3 align-top"
              >
                {department.description ?? '—'}
              </td>
            ))}
          </tr>
          <tr className="border-t border-border/70">
            <th
              scope="row"
              className="caption-2 text-muted-foreground sticky left-0 bg-card px-3 py-3 font-normal"
            >
              Services
            </th>
            {departments.map((department) => (
              <td
                key={department.id}
                className="body-5 px-3 py-3 align-top"
              >
                {department.services ?? '—'}
              </td>
            ))}
          </tr>
        </tbody>
      </table>
    </div>
  )
}
