import { Fragment } from 'react'
import { Navigate } from 'react-router'
import PageLink from '@/shared/ui/PageLink.jsx'

const GROUP_SIZE = 10

function numbersBetween(first, last) {
  return Array.from({ length: last - first + 1 }, (_, index) => first + index)
}

function visibleNumbers(pageNumber, pageCount) {
  if (pageCount <= GROUP_SIZE) {
    return numbersBetween(1, pageCount)
  }

  const groupStart = Math.floor(pageNumber / GROUP_SIZE) * GROUP_SIZE
  const first = Math.max(groupStart, 1)
  const last = Math.min(groupStart + GROUP_SIZE, pageCount)
  const numbers = new Set([1, ...numbersBetween(first, last), pageCount])
  return [...numbers]
}

function Pagination({ pageNumber, totalCount, size }) {
  const pageCount = Math.max(Math.ceil(totalCount / size), 1)

  if (pageNumber > pageCount) {
    return <Navigate to={`?page=${pageCount}`} replace />
  }

  if (pageCount === 1) {
    return null
  }

  const numbers = visibleNumbers(pageNumber, pageCount)

  return (
    <nav aria-label="페이지 이동" className="flex flex-wrap items-center justify-center gap-1">
      <PageLink pageNumber={pageNumber - 1} disabled={pageNumber === 1}>
        이전
      </PageLink>

      {numbers.map((number, index) => {
        const isSkipped = index > 0 && number > numbers[index - 1] + 1
        return (
          <Fragment key={number}>
            {isSkipped && <span className="px-1">…</span>}
            <PageLink pageNumber={number} current={number === pageNumber}>
              {number}
            </PageLink>
          </Fragment>
        )
      })}

      <PageLink pageNumber={pageNumber + 1} disabled={pageNumber === pageCount}>
        다음
      </PageLink>
    </nav>
  )
}

export default Pagination
