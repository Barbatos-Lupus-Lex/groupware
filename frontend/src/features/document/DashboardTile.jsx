import { cva } from 'class-variance-authority'
import { Link } from 'react-router'
import { cn } from '@/shared/lib/cn.js'

const tileVariant = cva('relative min-w-0 rounded-lg border p-5', {
  variants: {
    tone: {
      plain: 'border-line bg-white hover:border-line-strong',
      action: 'border-brand-600 bg-brand-600 text-white hover:bg-brand-700',
      alert: 'border-line bg-white text-red-700 hover:border-line-strong',
    },
  },
  defaultVariants: {
    tone: 'plain',
  },
})

function DashboardTile({ title, count, to, hint, tone, mark, className, children }) {
  return (
    <section className={cn(tileVariant({ tone }), className)}>
      <h2 className="flex items-center gap-2">
        {mark}
        <Link to={to} className="after:absolute after:inset-0">
          {title}
        </Link>
      </h2>
      <p className="mt-1">
        <span className="text-4xl font-semibold">{count}</span>
        <span className="ml-0.5">건</span>
      </p>
      {hint && count > 0 && <p className="mt-2 text-sm text-ink-mut">{hint}</p>}
      {children}
    </section>
  )
}

export default DashboardTile
