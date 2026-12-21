import { cn } from '@/shared/lib/cn.js'

function ErrorText({children, className}) {
  return (
    <p role="alert" className={cn('text-red-700', className)}>
      {children}
    </p>
  )
}

export default ErrorText
