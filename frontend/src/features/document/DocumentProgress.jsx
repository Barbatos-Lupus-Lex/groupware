import WaitingDays from '@/features/document/WaitingDays.jsx'

const STATUS_NAMES = {
  DRAFT: '임시저장',
  IN_PROGRESS: '결재 진행 중',
  COMPLETED: '완료',
  REJECTED: '반려',
}

function DocumentProgress({ status, approverName, waitingDays, delayed }) {
  const statusName = STATUS_NAMES[status]

  if (status !== 'IN_PROGRESS') {
    return statusName
  }

  if (waitingDays === undefined) {
    return `${statusName} · ${approverName} 차례`
  }

  return (
    <>
      {statusName} · {approverName} 차례 · <WaitingDays days={waitingDays} delayed={delayed} />
    </>
  )
}

export default DocumentProgress
