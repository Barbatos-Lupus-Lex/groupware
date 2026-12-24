import ConfirmDialog from '@/shared/ui/ConfirmDialog.jsx'

function WithdrawDialog({ documentTitle, onConfirm, onClose }) {
  return (
    <ConfirmDialog title="회수할까요?" confirmText="회수" onConfirm={onConfirm} onClose={onClose}>
      <p className="font-semibold wrap-anywhere">{documentTitle}</p>
      <p>회수하면 결재가 멈추고 임시저장으로 돌아갑니다.</p>
    </ConfirmDialog>
  )
}

export default WithdrawDialog
