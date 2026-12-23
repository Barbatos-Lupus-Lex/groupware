import { Navigate, Outlet } from 'react-router'
import { useMe } from '@/features/auth/authApi.js'
import LoginDialog from '@/features/auth/LoginDialog.jsx'
import RequireSameAccount from '@/layouts/RequireSameAccount.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

function RequireAuth() {
  const me = useMe()
  const loginRequired = me.error?.status === 401

  if (me.data) {
    return (
      <RequireSameAccount loginId={me.data.loginId}>
        <Outlet />
        {loginRequired && <LoginDialog loginId={me.data.loginId} />}
      </RequireSameAccount>
    )
  }

  if (loginRequired) {
    return <Navigate to="/login" replace />
  }

  return (
    <main className="page py-16">
      <QueryState query={me} loadingText="로그인 상태를 확인하고 있습니다." />
    </main>
  )
}

export default RequireAuth
