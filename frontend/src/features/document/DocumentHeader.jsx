import DocumentProgress from '@/features/document/DocumentProgress.jsx'
import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import Badge from '@/shared/ui/Badge.jsx'

function DocumentHeader({ view, approverName }) {
  return (
    <header className="space-y-2">
      <div className="flex flex-wrap items-center gap-2">
        <h1 className="text-2xl font-semibold break-keep wrap-anywhere">{view.title}</h1>
        {view.urgent && <Badge tone="alert">긴급</Badge>}
      </div>

      <p>
        <DocumentProgress status={view.documentStatus} approverName={approverName} />
        {view.documentStatus === 'COMPLETED' &&
          ` · ${view.documentNo} · ${formatDateTime(view.completedAt)}`}
      </p>

      <p className="text-sm text-ink-mut">
        기안 {view.drafter.departmentName} {view.drafter.name} · {view.formName}
        {view.lastSubmittedAt && ` · 상신 ${formatDateTime(view.lastSubmittedAt)}`}
      </p>
    </header>
  )
}

export default DocumentHeader
