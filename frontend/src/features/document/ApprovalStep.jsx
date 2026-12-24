import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import Badge from '@/shared/ui/Badge.jsx'

const STATUS_NAMES = {
  WAITING: '대기',
  CURRENT: '지금 차례',
  APPROVED: '승인',
  REJECTED: '반려',
  STOPPED: '중단',
}

const STATUS_CLASS_NAMES = {
  CURRENT: 'font-semibold text-brand-700',
  REJECTED: 'font-semibold text-red-700',
}

function ApprovalStep({ line }) {
  const personName = line.signer?.name ?? line.approverName

  return (
    <li className="flex flex-wrap gap-x-6 gap-y-1 px-4 py-3">
      <p className="w-32 text-sm/6 text-ink-mut wrap-anywhere">
        {line.step}. {line.stepDepartmentName} {line.stepDutyName}
      </p>

      <div className="min-w-0 flex-1 basis-52 space-y-1">
        <div className="flex flex-wrap items-center gap-x-6 gap-y-1">
          <p className="flex min-w-52 flex-wrap items-center gap-2">
            <span className="font-semibold wrap-anywhere">{personName}</span>
            {line.approvalProcessType === 'PROXY' && <Badge>{line.approverName} 대결</Badge>}
          </p>
          <p className={STATUS_CLASS_NAMES[line.approvalLineStatus]}>
            {STATUS_NAMES[line.approvalLineStatus]}
          </p>
          {line.processedAt && (
            <p className="text-sm text-ink-mut">{formatDateTime(line.processedAt)}</p>
          )}
        </div>

        {line.opinion && <p className="whitespace-pre-wrap wrap-anywhere">{line.opinion}</p>}
      </div>
    </li>
  )
}

export default ApprovalStep
