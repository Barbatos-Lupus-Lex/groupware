import { Link } from 'react-router'
import { useDocument } from '@/features/document/documentApi.js'
import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import Badge from '@/shared/ui/Badge.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

function RejectionNotice({ documentId }) {
  const documentView = useDocument(documentId)
  const lines = documentView.data?.rounds.flatMap((round) => round.lines) ?? []
  const rejectedLine = lines.find((line) => line.approvalLineStatus === 'REJECTED')

  return (
    <section className="space-y-2 rounded-md border border-red-700 bg-white p-4">
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
        <h2 className="font-semibold text-red-700">반려 사유</h2>

        {rejectedLine && (
          <div className="flex min-w-0 flex-wrap items-center gap-2 text-sm text-ink-mut">
            <span className="wrap-anywhere">{rejectedLine.signer.name}</span>
            {rejectedLine.approvalProcessType === 'PROXY' && (
              <Badge>{rejectedLine.approverName} 대결</Badge>
            )}
            <span>{formatDateTime(rejectedLine.processedAt)}</span>
          </div>
        )}

        <Link to={`/documents/${documentId}`} target="_blank" className="text-sm underline">
          문서 보기(새 탭)
        </Link>
      </div>

      <QueryState query={documentView} loadingText="반려 사유를 불러오고 있습니다." />

      {rejectedLine && <p className="whitespace-pre-wrap wrap-anywhere">{rejectedLine.opinion}</p>}
    </section>
  )
}

export default RejectionNotice
