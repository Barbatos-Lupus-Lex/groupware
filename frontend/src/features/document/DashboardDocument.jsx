import { Link } from 'react-router'
import Badge from '@/shared/ui/Badge.jsx'

function DashboardDocument({ to, title, urgent, children }) {
  return (
    <li className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-3">
      <span className="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1">
        <Link to={to} className="relative font-semibold break-keep wrap-anywhere hover:underline">
          {title}
        </Link>
        {urgent && <Badge tone="alert">긴급</Badge>}
      </span>
      <span className="text-sm text-ink-mut">{children}</span>
    </li>
  )
}

export default DashboardDocument
