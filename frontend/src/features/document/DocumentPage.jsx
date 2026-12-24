import { Fragment } from 'react'
import { useParams } from 'react-router'
import ApprovalLine from '@/features/document/ApprovalLine.jsx'
import ApprovalSection from '@/features/document/ApprovalSection.jsx'
import { useDocument } from '@/features/document/documentApi.js'
import DocumentHeader from '@/features/document/DocumentHeader.jsx'
import WithdrawButton from '@/features/document/WithdrawButton.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

function DocumentPage() {
  const params = useParams()
  const documentId = Number(params.documentId)
  const isDocumentId = Number.isSafeInteger(documentId) && documentId > 0
  const documentView = useDocument(isDocumentId ? documentId : null)

  const isGone = documentView.error?.status === 404
  const view = isGone ? undefined : documentView.data
  const lines = view?.rounds[0]?.lines ?? []
  const currentLine = lines.find((line) => line.approvalLineStatus === 'CURRENT')

  return (
    <section className="space-y-6">
      {!view && <h1 className="text-2xl font-semibold">문서 보기</h1>}

      {!isDocumentId && <ErrorText>문서를 찾을 수 없습니다.</ErrorText>}

      {isDocumentId && <QueryState query={documentView} loadingText="문서를 불러오고 있습니다." />}

      {documentView.isRefetchError && <ErrorText>{documentView.error.message}</ErrorText>}

      {view && (
        <Fragment key={view.documentId}>
          <DocumentHeader view={view} approverName={currentLine?.approverName} />
          <WithdrawButton view={view} />
          {lines.length > 0 && <ApprovalLine lines={lines} />}
          <p className="min-h-40 rounded-md border border-line bg-white p-4 whitespace-pre-wrap wrap-anywhere">
            {view.body}
          </p>
          <ApprovalSection view={view} lines={lines} />
        </Fragment>
      )}
    </section>
  )
}

export default DocumentPage
