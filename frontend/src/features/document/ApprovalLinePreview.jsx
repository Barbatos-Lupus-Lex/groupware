import { useApprovalLinePreview } from '@/features/document/documentApi.js'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

const APPROVER_TYPE_NAMES = {
  ACTING: '직무대리',
  DEPUTY_HEAD: '부부서장',
  PARENT_HEAD: '상위 부서장',
  DRAFTER: '본인 결재',
}

const calculatedTimeFormat = new Intl.DateTimeFormat('ko-KR', {
  month: 'long',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

function approverText(step) {
  const typeName = APPROVER_TYPE_NAMES[step.approverType]
  if (!typeName) {
    return step.approverName
  }
  return `${step.approverName} (${typeName})`
}

function ApprovalLinePreview({ documentId }) {
  const preview = useApprovalLinePreview(documentId)

  return (
    <section className="space-y-3 rounded-md border border-line bg-white p-4">
      <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <h2 className="font-semibold">결재선</h2>

        {preview.data && (
          <>
            <p className="text-sm text-ink-mut">
              {calculatedTimeFormat.format(new Date(preview.data.calculatedAt))}에 계산함
            </p>
            <button
              type="button"
              onClick={() => preview.refetch()}
              disabled={preview.isFetching}
              className={cn(buttonsVariant({ intent: 'secondary' }), 'px-3 py-1.5 text-sm')}
            >
              {preview.isFetching ? '계산 중…' : '다시 계산'}
            </button>
          </>
        )}
      </div>

      <QueryState query={preview} loadingText="결재선을 계산하고 있습니다." />

      {preview.data && (
        <ol className="flex flex-wrap gap-2">
          {preview.data.steps.map((step) => (
            <li key={step.step} className="min-w-0 rounded-md border border-line bg-surface px-3 py-2">
              <p className="text-sm text-ink-mut wrap-anywhere">
                {step.step}. {step.stepDepartmentName} {step.stepDutyName}
              </p>
              <p className="wrap-anywhere">{approverText(step)}</p>
            </li>
          ))}
        </ol>
      )}

      {preview.isRefetchError && <ErrorText>{preview.error.message}</ErrorText>}
    </section>
  )
}

export default ApprovalLinePreview
