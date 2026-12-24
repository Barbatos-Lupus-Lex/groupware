import { ACTION_NAMES } from '@/features/document/approvalActions.js'
import ConfirmDialog from '@/shared/ui/ConfirmDialog.jsx'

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
    <ConfirmDialog
      title={`${ACTION_NAMES[action]}할까요?`}
      confirmText={ACTION_NAMES[action]}
      onConfirm={onConfirm}
      onClose={onClose}
    >
      {view.viewer.availability === 'PROXY' && (
        <p className="wrap-anywhere">{currentLine.approverName}의 대결자로 처리합니다.</p>
      )}
      <p className="wrap-anywhere">
        {describeResult(action, view.drafter.name, nextLine?.approverName)}
      </p>
      <p>처리한 뒤에는 되돌릴 수 없습니다.</p>
    </ConfirmDialog>
  )
}

export default ApprovalDialog
