import { cva } from 'class-variance-authority'
import { Link } from 'react-router'

const pageLinkVariant = cva('min-w-9 rounded-md border px-2 py-1.5 text-center text-sm', {
  variants: {
    state: {
      link: 'border-line-strong bg-white hover:bg-surface',
      current: 'border-brand-600 bg-brand-600 font-semibold text-white',
      disabled: 'border-line-strong bg-white opacity-50',
    },
  },
})

function PageLink({ pageNumber, current, disabled, children }) {
  if (current) {
    return (
      <span aria-current="page" className={pageLinkVariant({ state: 'current' })}>
        {children}
      </span>
    )
  }

  if (disabled) {
    return <span className={pageLinkVariant({ state: 'disabled' })}>{children}</span>
  }

  return (
    <Link to={`?page=${pageNumber}`} className={pageLinkVariant({ state: 'link' })}>
      {children}
    </Link>
  )
}

export default PageLink
