import { useApprovalLinePreview } from '@/features/document/documentApi.js'
import ConfirmDialog from '@/shared/ui/ConfirmDialog.jsx'

function SubmitDialog({ documentId, submitText, onSubmit, onClose }) {
  const preview = useApprovalLinePreview(documentId)
  const approverNames = preview.data?.steps.map((step) => step.approverName).join(', ')

  return (
    <ConfirmDialog
      title={`${submitText}할까요?`}
      confirmText={submitText}
      onConfirm={onSubmit}
      onClose={onClose}
    >
      {approverNames && <p className="wrap-anywhere">결재 순서: {approverNames}</p>}
      <p>{submitText}하면 회수나 반려 전에는 고칠 수 없습니다.</p>
    </ConfirmDialog>
  )
}

export default SubmitDialog
