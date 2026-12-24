import { useSearchParams } from 'react-router'

export function usePageNumber() {
  const [searchParams] = useSearchParams()
  const page = searchParams.get('page') ?? ''
  const isPageNumber = /^[1-9]\d{0,3}$/.test(page)
  return isPageNumber ? Number(page) : 1
}
