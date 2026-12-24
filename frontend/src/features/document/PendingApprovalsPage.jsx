import { Link } from 'react-router'
import { usePendingApprovals } from '@/features/document/documentApi.js'
import WaitingDays from '@/features/document/WaitingDays.jsx'
import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import Badge from '@/shared/ui/Badge.jsx'
import DataTable from '@/shared/ui/DataTable.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'
import TableCell from '@/shared/ui/TableCell.jsx'

const HEADERS = ['제목', '대기', '도착', '기안자', '양식']

function PendingApprovalsPage() {
  const approvals = usePendingApprovals()
  const items = approvals.data?.items ?? []

  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">
        결재할 문서 {approvals.data && `${approvals.data.totalCount}건`}
      </h1>

      <QueryState query={approvals} loadingText="문서를 불러오고 있습니다." />

      {approvals.isRefetchError && <ErrorText>{approvals.error.message}</ErrorText>}

      {approvals.data && items.length === 0 && <p>결재할 문서가 없습니다.</p>}

      {items.length > 0 && (
        <DataTable headers={HEADERS}>
          {items.map((item) => (
            <tr key={item.documentId}>
              <TableCell className="w-full min-w-44 whitespace-normal">
                <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
                  <Link
                    to={`/documents/${item.documentId}`}
                    className="font-semibold break-keep wrap-anywhere hover:underline"
                  >
                    {item.title}
                  </Link>
                  {item.urgent && <Badge tone="alert">긴급</Badge>}
                  {item.submissionRound > 1 && <Badge>재상신</Badge>}
                  {item.originalApproverName && <Badge>{item.originalApproverName} 대결</Badge>}
                </div>
              </TableCell>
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
    </section>
  )
}

export default PendingApprovalsPage
