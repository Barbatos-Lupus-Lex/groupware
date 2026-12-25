import { useEffect } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { NavLink, useLocation } from 'react-router'
import { documentKeys, usePendingApprovals } from '@/features/document/documentApi.js'
import UnviewedMark from '@/features/document/UnviewedMark.jsx'

function PendingApprovalsMenu({ className }) {
  const pendingApprovals = usePendingApprovals(1)
  const queryClient = useQueryClient()
  const { pathname } = useLocation()
  const totalCount = pendingApprovals.data?.totalCount ?? 0
  const unviewedCount = pendingApprovals.data?.unviewedCount ?? 0

  useEffect(() => {
    queryClient.invalidateQueries({ queryKey: documentKeys.pendingApprovals }, { cancelRefetch: false })
  }, [pathname, queryClient])

  return (
    <>
      <span className="-mr-1.5 flex w-4.5">{unviewedCount > 0 && <UnviewedMark />}</span>
      <NavLink to="/approvals/pending" className={className}>
        결재할 문서{totalCount > 0 && ` (${totalCount})`}
      </NavLink>
    </>
  )
}

export default PendingApprovalsMenu
