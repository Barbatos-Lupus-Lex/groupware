import { useLocation, useParams } from 'react-router'
import ApprovalLinePreview from '@/features/document/ApprovalLinePreview.jsx'
import { useDraft } from '@/features/document/documentApi.js'
import DraftEditor from '@/features/document/DraftEditor.jsx'
import RejectionNotice from '@/features/document/RejectionNotice.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

function EditDocumentPage() {
  const params = useParams()
  const location = useLocation()
  const documentId = Number(params.documentId)
  const isDocumentId = Number.isSafeInteger(documentId) && documentId > 0
  const draft = useDraft(isDocumentId ? documentId : null)

  return (
    <section className="space-y-6">
      <h1 className="text-2xl font-semibold">이어 쓰기</h1>

      {!isDocumentId && <ErrorText>문서를 찾을 수 없습니다.</ErrorText>}

      {isDocumentId && <QueryState query={draft} loadingText="문서를 불러오고 있습니다." />}

      {draft.isRefetchError && <ErrorText>{draft.error.message}</ErrorText>}

      {draft.data && (
        <>
          {location.state?.withdrawn && <p>회수했습니다. 고친 뒤 다시 상신해 주세요.</p>}
          {draft.data.documentStatus === 'REJECTED' && <RejectionNotice documentId={documentId} />}
          <ApprovalLinePreview documentId={documentId} />
          <DraftEditor key={draft.dataUpdatedAt} draft={draft.data} onReload={() => draft.refetch()} />
        </>
      )}
    </section>
  )
}

export default EditDocumentPage
