import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import Dialog from '@/shared/ui/Dialog.jsx'

function ConfirmDialog({ title, confirmText, onConfirm, onClose, children }) {
  return (
    <Dialog title={title} onClose={onClose}>
      {children}

      <form method="dialog" className="flex justify-end gap-2">
        <button type="submit" className={buttonsVariant({ intent: 'secondary' })}>
          취소
        </button>
        <button type="button" onClick={onConfirm} className={buttonsVariant()}>
          {confirmText}
        </button>
      </form>
    </Dialog>
  )
}

export default ConfirmDialog
