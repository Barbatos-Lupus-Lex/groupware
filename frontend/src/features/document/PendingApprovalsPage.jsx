import { usePendingApprovals } from '@/features/document/documentApi.js'
import DocumentTitleCell from '@/features/document/DocumentTitleCell.jsx'
import UnviewedMark from '@/features/document/UnviewedMark.jsx'
import WaitingDays from '@/features/document/WaitingDays.jsx'
import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import { usePageNumber } from '@/shared/lib/usePageNumber.js'
import Badge from '@/shared/ui/Badge.jsx'
import DataTable from '@/shared/ui/DataTable.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import Pagination from '@/shared/ui/Pagination.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'
import TableCell from '@/shared/ui/TableCell.jsx'

const HEADERS = ['제목', '대기', '도착', '기안자', '양식']

function PendingApprovalsPage() {
  const pageNumber = usePageNumber()
  const approvals = usePendingApprovals(pageNumber)
  const items = approvals.data?.items ?? []
  const hasUnviewed = items.some((item) => item.unviewed)

  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">
        결재할 문서 {approvals.data && `${approvals.data.totalCount}건`}
      </h1>

      <QueryState query={approvals} loadingText="문서를 불러오고 있습니다." />

      {approvals.isRefetchError && <ErrorText>{approvals.error.message}</ErrorText>}

      {approvals.data?.totalCount === 0 && <p>결재할 문서가 없습니다.</p>}

      {items.length > 0 && (
        <DataTable headers={HEADERS} updating={approvals.isPlaceholderData}>
          {items.map((item) => (
            <tr key={item.documentId}>
              <DocumentTitleCell
                to={`/documents/${item.documentId}`}
                title={item.title}
                urgent={item.urgent}
                mark={hasUnviewed && <span className="flex w-4.5 shrink-0">{item.unviewed && <UnviewedMark />}</span>}
              >
                {item.submissionRound > 1 && <Badge>재상신</Badge>}
                {item.originalApproverName && <Badge>{item.originalApproverName} 대결</Badge>}
              </DocumentTitleCell>
              <TableCell>
                <WaitingDays days={item.waitingDays} delayed={item.delayed} />
              </TableCell>
              <TableCell>{formatDateTime(item.arrivedAt)}</TableCell>
              <TableCell>
                {item.drafterDepartmentName} {item.drafterName}
              </TableCell>
              <TableCell>{item.formName}</TableCell>
            </tr>
          ))}
        </DataTable>
      )}

      {approvals.data && (
        <Pagination
          pageNumber={pageNumber}
          totalCount={approvals.data.totalCount}
          size={approvals.data.size}
        />
      )}
    </section>
  )
}

export default PendingApprovalsPage
