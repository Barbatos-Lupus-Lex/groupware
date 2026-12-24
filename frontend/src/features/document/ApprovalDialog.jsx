import { ACTION_NAMES } from '@/features/document/approvalActions.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import Dialog from '@/shared/ui/Dialog.jsx'

function describeResult(action, drafterName, nextApproverName) {
  if (action === 'reject') {
    return `반려하면 문서가 ${drafterName}에게 돌아갑니다.`
  }
  if (nextApproverName) {
    return `승인하면 ${nextApproverName}에게 결재가 넘어갑니다.`
  }
  return '마지막 결재입니다. 승인하면 문서가 완료됩니다.'
}

function ApprovalDialog({ action, view, lines, onConfirm, onClose }) {
  const currentLine = lines.find((line) => line.approvalLineStatus === 'CURRENT')
  const nextLine = lines.find((line) => line.approvalLineStatus === 'WAITING')

  return (
    <Dialog title={`${ACTION_NAMES[action]}할까요?`} onClose={onClose}>
      {view.viewer.availability === 'PROXY' && (
        <p className="wrap-anywhere">{currentLine.approverName}의 대결자로 처리합니다.</p>
      )}
      <p className="wrap-anywhere">
        {describeResult(action, view.drafter.name, nextLine?.approverName)}
      </p>
      <p>처리한 뒤에는 되돌릴 수 없습니다.</p>

      <form method="dialog" className="flex justify-end gap-2">
        <button type="submit" className={buttonsVariant({ intent: 'secondary' })}>
          취소
        </button>
        <button type="button" onClick={onConfirm} className={buttonsVariant()}>
          {ACTION_NAMES[action]}
        </button>
      </form>
    </Dialog>
  )
}

export default ApprovalDialog
