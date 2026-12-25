import { Link } from 'react-router'
import Badge from '@/shared/ui/Badge.jsx'
import TableCell from '@/shared/ui/TableCell.jsx'

function DocumentTitleCell({ to, title, urgent, mark, children }) {
  return (
    <TableCell className="w-full min-w-44 whitespace-normal">
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
        <span className="flex min-w-0 items-baseline gap-2">
          {mark}
          <Link to={to} className="font-semibold break-keep wrap-anywhere hover:underline">
            {title}
          </Link>
        </span>
        {urgent && <Badge tone="alert">긴급</Badge>}
        {children}
      </div>
    </TableCell>
  )
}

export default DocumentTitleCell
