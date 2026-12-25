import DashboardDocument from '@/features/document/DashboardDocument.jsx'
import DashboardTile from '@/features/document/DashboardTile.jsx'
import { useMyDocumentSummary, usePendingApprovals } from '@/features/document/documentApi.js'
import { documentPath } from '@/features/document/documentPath.js'
import UnviewedMark from '@/features/document/UnviewedMark.jsx'
import WaitingDays from '@/features/document/WaitingDays.jsx'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

const MINE_PATH = '/documents/mine'

function shortcutPath(count, items) {
  return count === 1 ? documentPath(items[0]) : MINE_PATH
}

function DashboardPage() {
  const pendingApprovals = usePendingApprovals(1)
  const summary = useMyDocumentSummary()
  const notReady = [pendingApprovals, summary].find((query) => !query.data)

  if (notReady) {
    return (
      <section className="space-y-4">
        <h1 className="text-2xl font-semibold">대시보드</h1>
        <QueryState query={notReady} loadingText="문서를 불러오고 있습니다." />
      </section>
    )
  }

  const { totalCount: pendingCount, unviewedCount } = pendingApprovals.data
  const firstPending = pendingApprovals.data.items[0]
  const { counts, inProgressItems, completedItems, rejectedItems, draftItems } = summary.data
  const refetchError = pendingApprovals.error ?? summary.error

  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">대시보드</h1>

      {refetchError && <ErrorText>{refetchError.message}</ErrorText>}

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <DashboardTile
          title="결재 중인 내 문서"
          count={counts.inProgressCount}
          to={MINE_PATH}
          className="col-span-2 lg:row-span-2"
        >
          <ul className="mt-4 divide-y divide-line border-t border-line empty:hidden">
            {inProgressItems.map((item) => (
              <DashboardDocument key={item.documentId} to={documentPath(item)} title={item.title} urgent={item.urgent}>
                {item.currentApproverName} 차례 · <WaitingDays days={item.waitingDays} delayed={item.delayed} />
              </DashboardDocument>
            ))}
          </ul>
        </DashboardTile>

        <DashboardTile
          title="결재할 문서"
          count={pendingCount}
          to="/approvals/pending"
          tone={pendingCount > 0 ? 'action' : 'plain'}
          mark={unviewedCount > 0 && <UnviewedMark />}
          className="col-span-2"
        >
          {firstPending && (
            <ul className="mt-3 rounded-md bg-white px-4 text-ink">
              <DashboardDocument
                to={`/documents/${firstPending.documentId}`}
                title={firstPending.title}
                urgent={firstPending.urgent}
              >
                {firstPending.drafterName} · <WaitingDays days={firstPending.waitingDays} delayed={firstPending.delayed} />
              </DashboardDocument>
            </ul>
          )}
        </DashboardTile>

        <DashboardTile
          title="반려됨"
          count={counts.rejectedCount}
          to={shortcutPath(counts.rejectedCount, rejectedItems)}
          tone={counts.rejectedCount > 0 ? 'alert' : 'plain'}
          hint="고쳐서 재상신"
        />

        <DashboardTile
          title="임시저장"
          count={counts.draftCount}
          to={shortcutPath(counts.draftCount, draftItems)}
          hint="이어 쓰기"
        />

        <DashboardTile
          title="결재 완료"
          count={counts.completedCount}
          to={MINE_PATH}
          className="col-span-2 lg:col-span-3"
        >
          <ul className="mt-4 divide-y divide-line border-t border-line empty:hidden">
            {completedItems.slice(0, 2).map((item) => (
              <DashboardDocument key={item.documentId} to={documentPath(item)} title={item.title} urgent={item.urgent}>
                {item.documentNo}
              </DashboardDocument>
            ))}
          </ul>
        </DashboardTile>

        <DashboardTile
          title="내가 기안한 문서"
          count={counts.totalCount}
          to={MINE_PATH}
          hint="전체 보기"
          className="col-span-2 lg:col-span-1"
        />
      </div>
    </section>
  )
}

export default DashboardPage
