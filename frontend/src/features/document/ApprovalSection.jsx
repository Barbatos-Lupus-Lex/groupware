import { useState } from 'react'
import { Link } from 'react-router'
import { ACTION_NAMES } from '@/features/document/approvalActions.js'
import ApprovalDialog from '@/features/document/ApprovalDialog.jsx'
import { useProcessApproval } from '@/features/document/documentApi.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import LabeledField from '@/shared/ui/LabeledField.jsx'

const PROCESSABLE = ['SELF', 'SELF_WITH_PROXY_OVERLAP', 'PROXY']

function ApprovalSection({ view, lines }) {
  const [opinion, setOpinion] = useState('')
  const [rejectTried, setRejectTried] = useState(false)
  const [confirmingAction, setConfirmingAction] = useState(null)
  const [checkedRound, setCheckedRound] = useState(view.submissionRound)
  const processApproval = useProcessApproval(view.documentId)

  const { availability, notice } = view.viewer
  const processable = PROCESSABLE.includes(availability)
  const resubmitted = processable && view.submissionRound !== checkedRound
  const processed = processApproval.isSuccess && !resubmitted
  const failed = processApproval.isError && !resubmitted
  const sentAction = processApproval.variables?.action
  const pendingAction = processApproval.isPending ? sentAction : null
  const opinionEmpty = opinion.trim() === ''

  function handleReject() {
    setRejectTried(true)
    if (opinionEmpty) {
      return
    }
    setConfirmingAction('reject')
  }

  function handleConfirm() {
    setConfirmingAction(null)
    processApproval.mutate(
      { action: confirmingAction, submissionRound: checkedRound, opinion },
      {
        onSuccess: () => {
          setOpinion('')
          setRejectTried(false)
        },
      },
    )
  }

  function handleCheck() {
    setCheckedRound(view.submissionRound)
    processApproval.reset()
  }

  if (!processable && !notice && processApproval.isIdle) {
    return null
  }

  return (
    <section className="flex flex-col gap-3 rounded-md border border-line bg-white p-4">
      <h2 className="font-semibold">결재</h2>

      {notice && <p>{notice}</p>}

      {resubmitted && (
        <div className="space-y-2">
          <p>기안자가 문서를 다시 상신했습니다. 바뀐 내용을 확인해 주세요.</p>
          <button type="button" onClick={handleCheck} className={buttonsVariant({ intent: 'secondary' })}>
            확인했습니다
          </button>
        </div>
      )}

      {processed && (
        <p>
          {ACTION_NAMES[sentAction]}했습니다.{' '}
          <Link to="/approvals/pending" className="underline">
            결재할 문서로 이동
          </Link>
        </p>
      )}

      {failed && <ErrorText>{processApproval.error.message}</ErrorText>}

      {failed && processApproval.error.status === 0 && (
        <p>이미 {ACTION_NAMES[sentAction]}되었을 수 있습니다.</p>
      )}

      {processable && (
        <fieldset disabled={processApproval.isPending || resubmitted} className="min-w-0 space-y-3">
          <LabeledField
            label="의견 (반려할 때는 꼭 써야 합니다)"
            as="textarea"
            id="opinion"
            rows={3}
            maxLength={1000}
            value={opinion}
            onChange={(event) => setOpinion(event.target.value)}
          />

          {rejectTried && opinionEmpty && <ErrorText>반려하는 이유를 의견에 써 주세요.</ErrorText>}

          <div className="flex flex-wrap gap-2">
            <button type="button" onClick={handleReject} className={buttonsVariant({ intent: 'secondary' })}>
              {pendingAction === 'reject' ? '반려 중…' : '반려'}
            </button>
            <button type="button" onClick={() => setConfirmingAction('approve')} className={buttonsVariant()}>
              {pendingAction === 'approve' ? '승인 중…' : '승인'}
            </button>
          </div>
        </fieldset>
      )}

      {confirmingAction && (
        <ApprovalDialog
          action={confirmingAction}
          view={view}
          lines={lines}
          onConfirm={handleConfirm}
          onClose={() => setConfirmingAction(null)}
        />
      )}
    </section>
  )
}

export default ApprovalSection
