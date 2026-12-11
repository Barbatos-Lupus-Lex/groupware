import {useState} from 'react'
import {Navigate} from 'react-router'
import {useLogin, useMe} from '@/features/auth/authApi.js'

function LoginPage() {
  const me = useMe()
  const login = useLogin()
  const [loginId, setLoginId] = useState('')
  const [password, setPassword] = useState('')

  if (me.isSuccess) {
    return <Navigate to="/" replace/>
  }

  if (me.isPending) {
    return <p className="page py-16 text-ink-mut">확인 중...</p>
  }

  function handleSubmit(event) {
    event.preventDefault()
    login.mutate({loginId, password})
  }

  return (
    <main className="page flex min-h-dvh items-center justify-center py-16">
      <form onSubmit={handleSubmit} className="w-full max-w-sm space-y-4">
        <h1 className="text-2xl font-semibold">로그인</h1>

        <div>
          <label htmlFor="loginId" className="block text-sm text-ink-mut">
            아이디
          </label>
          <input id="loginId"
                 name="loginId"
                 type="text"
                 autoComplete="username"
                 required
                 maxLength={50}
                 value={loginId}
                 onChange={(event) => setLoginId(event.target.value)}
                 className="mt-1 w-full rounded-md border border-line-strong bg-white px-3 py-2 text-base"/>
        </div>

        <div>
          <label htmlFor="password" className="block text-sm text-ink-mut">
            비밀번호
          </label>
          <input id="password"
                 name="password"
                 type="password"
                 autoComplete="current-password"
                 required
                 maxLength={128}
                 value={password}
                 onChange={(event) => setPassword(event.target.value)}
                 className="mt-1 w-full rounded-md border border-line-strong bg-white px-3 py-2 text-base"
          />
        </div>

        {login.isError && (
          <p role="alert" className="text-sm text-red-700">
            {login.error.message}
          </p>
        )}
        <button
          type="submit"
          disabled={login.isPending}
          className="w-full rounded-md bg-brand-600 px-4 py-2 text-base text-white disabled: hover:bg-brand-700 disabled:hover:bg-brand-600"
        >
          {login.isPending ? '로그인 중…' : '로그인'}
        </button>
      </form>
    </main>
  )
}

export default LoginPage
