import { useApprovalLinePreview } from '@/features/document/documentApi.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import Dialog from '@/shared/ui/Dialog.jsx'

function SubmitDialog({ documentId, submitText, onSubmit, onClose }) {
  const preview = useApprovalLinePreview(documentId)
  const approverNames = preview.data?.steps.map((step) => step.approverName).join(', ')

  return (
    <Dialog title={`${submitText}할까요?`} onClose={onClose}>
      {approverNames && <p className="wrap-anywhere">결재 순서: {approverNames}</p>}
      <p>{submitText}하면 회수나 반려 전에는 고칠 수 없습니다.</p>

      <form method="dialog" className="flex justify-end gap-2">
        <button type="submit" className={buttonsVariant({ intent: 'secondary' })}>
          취소
        </button>
        <button type="button" onClick={onSubmit} className={buttonsVariant()}>
          {submitText}
        </button>
      </form>
    </Dialog>
  )
}

export default SubmitDialog
