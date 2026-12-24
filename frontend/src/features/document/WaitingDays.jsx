import Badge from '@/shared/ui/Badge.jsx'

function WaitingDays({ days, delayed }) {
  return (
    <span className="inline-flex items-center gap-2">
      {days === 0 ? '오늘' : `${days}일 경과`}
      {delayed && <Badge tone="alert">지연</Badge>}
    </span>
  )
}

export default WaitingDays
