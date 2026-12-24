import { cn } from '@/shared/lib/cn.js'

function TableCell({ className, children }) {
  return <td className={cn('px-4 py-3 whitespace-nowrap', className)}>{children}</td>
}

export default TableCell
