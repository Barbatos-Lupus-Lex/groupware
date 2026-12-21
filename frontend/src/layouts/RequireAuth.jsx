import { Outlet } from 'react-router'
import { useMe } from '@/features/auth/authApi.js'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function RequireAuth() {
  const me = useMe()

  if (me.isPending) {
    return <p className="page py-16 text-ink-mut">로그인 상태를 확인하고 있습니다.</p>
  }

  if (me.isError) {
    if (me.error.status === 401) {
      return null
    }
    return (
      <main className="page py-16">
        <ErrorText>
          {me.error.message}
        </ErrorText>
        <button type="button" onClick={()=>me.refetch()} className={cn(buttonsVariant(),'mt-4')}>
          다시 시도
        </button>
      </main>
    )
  }
  return <Outlet />
}

export default RequireAuth
