import { useNavigate } from 'react-router'
import { useLogout, useMe } from '@/features/auth/authApi.js'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function HomePage() {
  const {data} = useMe()
  const logout = useLogout()
  const navigate = useNavigate()

  function handleLogout() {
    logout.mutate(undefined, {
      onSuccess: () => navigate('/login', {replace:true})
    })
  }

  return (
    <main className="page py-16">
      <h1 className="text-2xl font-semibold">{data?.loginId} 님</h1>

      <button type="button" onClick={handleLogout} disabled={logout.isPending} className={cn(buttonsVariant({ intent: 'secondary' }), 'mt-6')}>
        {logout.isPending ? '로그아웃 중...' : "로그아웃"}
      </button>

      {logout.isError && (
        <ErrorText>
          {logout.error.message}
        </ErrorText>
      )}
    </main>
  )
}

export default HomePage
