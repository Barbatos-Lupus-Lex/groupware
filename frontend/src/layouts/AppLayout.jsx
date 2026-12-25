import { Link, NavLink, Outlet, useNavigate } from 'react-router'
import { useExtendLogin, useLogout, useMe } from '@/features/auth/authApi.js'
import PendingApprovalsMenu from '@/features/document/PendingApprovalsMenu.jsx'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function menuClassName({ isActive }) {
  return cn(
    'rounded-md px-2 py-1',
    isActive ? 'bg-brand-50 font-semibold text-brand-700' : 'hover:bg-surface',
  )
}

function AppLayout() {
  const me = useMe()
  const logout = useLogout()
  const extendLogin = useExtendLogin()
  const navigate = useNavigate()
  const employee = me.data?.employee
  const displayName = employee?.name ?? me.data?.loginId
  const departmentName = employee?.departmentName

  function handleLogout() {
    logout.mutate(undefined, {
      onSuccess: () => navigate('/login', { replace: true }),
    })
  }

  return (
    <>
      <header className="border-b border-line bg-white">
        <div className="page flex flex-wrap items-center gap-x-6 gap-y-2 py-3">
          <Link to="/" className="text-lg font-semibold text-brand-600">
            그룹웨어
          </Link>
          <nav className="flex flex-wrap items-center gap-x-2 gap-y-1">
            <PendingApprovalsMenu className={menuClassName} />
            <NavLink to="/documents/mine" className={menuClassName}>내 문서</NavLink>
            <NavLink to="/documents/new" className={menuClassName}>새 문서</NavLink>
          </nav>
          <div className="ml-auto flex min-w-0 items-center gap-3">
            <span className="min-w-0 text-sm wrap-anywhere">{displayName}</span>
            {departmentName && (
              <span className="min-w-0 text-sm text-ink-mut wrap-anywhere">{departmentName}</span>
            )}
            <button
              type="button"
              onClick={handleLogout}
              disabled={logout.isPending}
              className={cn(buttonsVariant({ intent: 'secondary' }), 'px-3 py-1.5 text-sm')}
            >
              {logout.isPending ? '로그아웃 중...' : '로그아웃'}
            </button>
          </div>
        </div>
        {logout.isError && (
          <div className="page pb-3">
            <ErrorText className="text-sm">
              {logout.error.message}
            </ErrorText>
          </div>
        )}
      </header>
      <main onInput={extendLogin} className="page py-8">
        <Outlet />
      </main>
    </>
  )
}

export default AppLayout
