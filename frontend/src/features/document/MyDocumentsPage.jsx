import { useState } from 'react'
import { Link } from 'react-router'
import { useMyDocuments, useWithdrawDocument } from '@/features/document/documentApi.js'
import DocumentProgress from '@/features/document/DocumentProgress.jsx'
import DocumentTitleCell from '@/features/document/DocumentTitleCell.jsx'
import WithdrawDialog from '@/features/document/WithdrawDialog.jsx'
import WithdrawResult from '@/features/document/WithdrawResult.jsx'
import { cn } from '@/shared/lib/cn.js'
import { formatDateTime } from '@/shared/lib/formatDateTime.js'
import { usePageNumber } from '@/shared/lib/usePageNumber.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import DataTable from '@/shared/ui/DataTable.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import Pagination from '@/shared/ui/Pagination.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'
import TableCell from '@/shared/ui/TableCell.jsx'

const HEADERS = ['제목', '진행 상황', '최근 변경', '문서 번호', '양식', '회수']

function documentPath(item) {
  if (item.documentStatus === 'DRAFT') {
    return `/documents/${item.documentId}/edit`
  }
  return `/documents/${item.documentId}`
}

function MyDocumentsPage() {
  const [confirmingItem, setConfirmingItem] = useState(null)
  const pageNumber = usePageNumber()
  const documents = useMyDocuments(pageNumber)
  const withdrawDocument = useWithdrawDocument()
  const items = documents.data?.items ?? []

  function handleConfirm() {
    setConfirmingItem(null)
    withdrawDocument.mutate(confirmingItem, {
      onSettled: () => window.scrollTo(0, 0),
    })
  }

  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">
        내 문서 {documents.data && `${documents.data.totalCount}건`}
      </h1>

      <QueryState query={documents} loadingText="문서를 불러오고 있습니다." />

      {documents.isRefetchError && <ErrorText>{documents.error.message}</ErrorText>}

      {documents.data?.totalCount === 0 && (
        <>
          <p>작성한 문서가 없습니다.</p>
          <Link to="/documents/new" className={buttonsVariant()}>
            새 문서
          </Link>
        </>
      )}

      <WithdrawResult withdrawDocument={withdrawDocument} />

      {confirmingItem && (
        <WithdrawDialog
          documentTitle={confirmingItem.title}
          onConfirm={handleConfirm}
          onClose={() => setConfirmingItem(null)}
        />
      )}

      {items.length > 0 && (
        <DataTable headers={HEADERS} updating={documents.isPlaceholderData || withdrawDocument.isPending}>
          {items.map((item) => (
            <tr key={item.documentId}>
              <DocumentTitleCell to={documentPath(item)} title={item.title} urgent={item.urgent} />
              <TableCell>
                <DocumentProgress
                  status={item.documentStatus}
                  approverName={item.currentApproverName}
                  waitingDays={item.waitingDays}
                  delayed={item.delayed}
                />
              </TableCell>
              <TableCell>{formatDateTime(item.updatedAt)}</TableCell>
              <TableCell>{item.documentNo ?? '-'}</TableCell>
              <TableCell>{item.formName}</TableCell>
              <TableCell className="py-2">
                {item.withdrawable && (
                  <button
                    type="button"
                    onClick={() => setConfirmingItem(item)}
                    disabled={withdrawDocument.isPending}
                    aria-label={`회수 ${item.title}`}
                    className={cn(buttonsVariant({ intent: 'secondary' }), 'px-3 py-1 text-sm')}
                  >
                    회수
                  </button>
                )}
              </TableCell>
            </tr>
          ))}
        </DataTable>
      )}

      {documents.data && (
        <Pagination
          pageNumber={pageNumber}
          totalCount={documents.data.totalCount}
          size={documents.data.size}
        />
      )}
    </section>
  )
}

export default MyDocumentsPage
