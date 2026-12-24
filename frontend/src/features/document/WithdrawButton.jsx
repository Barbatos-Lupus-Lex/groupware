import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useWithdrawDocument } from '@/features/document/documentApi.js'
import WithdrawDialog from '@/features/document/WithdrawDialog.jsx'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function WithdrawButton({ view }) {
  const [confirming, setConfirming] = useState(false)
  const withdrawDocument = useWithdrawDocument()
  const navigate = useNavigate()

  const { withdrawable } = view.viewer

  function handleConfirm() {
    setConfirming(false)
    withdrawDocument.mutate(
      { documentId: view.documentId, submissionRound: view.submissionRound },
      {
        onSuccess: () =>
          navigate(`/documents/${view.documentId}/edit`, {
            replace: true,
            state: { withdrawn: true },
          }),
      },
    )
  }

  if (!withdrawable && !confirming && !withdrawDocument.isError) {
    return null
  }

  return (
    <div className="flex flex-col items-start gap-2">
      {withdrawable && (
        <button
          type="button"
          onClick={() => setConfirming(true)}
          disabled={withdrawDocument.isPending}
          className={buttonsVariant({ intent: 'secondary' })}
        >
          {withdrawDocument.isPending ? '회수 중…' : '회수'}
        </button>
      )}

      {withdrawDocument.isError && <ErrorText>{withdrawDocument.error.message}</ErrorText>}

      {withdrawDocument.error?.status === 0 && <p>이미 회수되었을 수 있습니다.</p>}

      {confirming && (
        <WithdrawDialog
          documentTitle={view.title}
          onConfirm={handleConfirm}
          onClose={() => setConfirming(false)}
        />
      )}
    </div>
  )
}

export default WithdrawButton
