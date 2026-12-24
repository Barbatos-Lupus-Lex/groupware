import { cva } from 'class-variance-authority'

const badgeVariant = cva('inline-block rounded border px-1.5 text-sm whitespace-nowrap', {
  variants: {
    tone: {
      alert: 'border-red-700 text-red-700',
      neutral: 'border-line-strong text-ink-mut',
    },
  },
  defaultVariants: {
    tone: 'neutral',
  },
})

function Badge({ tone, children }) {
  return <span className={badgeVariant({ tone })}>{children}</span>
}

export default Badge
