import { cva } from 'class-variance-authority'

export const buttonsVariant = cva(
  'inline-block rounded-md px-4 py-2 text-base disabled:opacity-50',
  {
    variants: {
      intent: {
        primary: 'bg-brand-600 text-white hover:bg-brand-700 disabled:hover:bg-brand-600',
        secondary: 'border border-line-strong bg-white'
      },
    },
    defaultVariants: {
      intent: 'primary'
    }
  }
)
