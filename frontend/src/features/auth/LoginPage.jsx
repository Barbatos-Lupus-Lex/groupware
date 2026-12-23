import { Navigate } from 'react-router'
import { useLogin, useMe } from '@/features/auth/authApi.js'
import LoginForm from '@/features/auth/LoginForm.jsx'

function LoginPage() {
  const me = useMe()
  const login = useLogin()

  if (me.isSuccess) {
    return <Navigate to="/" replace/>
  }

  if (me.isPending && !login.isPending) {
    return <p className="page py-16 text-ink-mut">확인 중...</p>
  }

  return (
    <main className="page flex min-h-dvh items-center justify-center py-16">
      <div className="w-full max-w-sm space-y-4">
        <h1 className="text-2xl font-semibold">로그인</h1>
        <LoginForm login={login} />
      </div>
    </main>
  )
}

export default LoginPage
