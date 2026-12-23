import { useId, useLayoutEffect, useRef } from 'react'
import { cn } from '@/shared/lib/cn.js'

function Dialog({ title, className, children, ...dialogProps }) {
  const dialogRef = useRef(null)
  const titleId = useId()

  useLayoutEffect(() => {
    const dialog = dialogRef.current
    dialog.showModal()
    return () => dialog.close()
  }, [])

  return (
    <dialog
      {...dialogProps}
      ref={dialogRef}
      aria-labelledby={titleId}
      className={cn(
        'm-auto w-md break-keep space-y-4 rounded-md border border-line bg-white p-6 text-ink backdrop:bg-ink/50',
        className,
      )}
    >
      <h2 id={titleId} className="text-lg font-semibold">{title}</h2>
      {children}
    </dialog>
  )
}

export default Dialog
