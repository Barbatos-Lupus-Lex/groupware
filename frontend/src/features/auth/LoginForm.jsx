import { useState } from 'react'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import LabeledField from '@/shared/ui/LabeledField.jsx'

function LoginForm({ login, defaultLoginId = '' }) {
  const [loginId, setLoginId] = useState(defaultLoginId)
  const [password, setPassword] = useState('')

  function handleSubmit(event) {
    event.preventDefault()
    login.mutate({ loginId, password }, { onError: () => setPassword('') })
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <LabeledField
        label="아이디"
        id="loginId"
        name="loginId"
        type="text"
        autoComplete="username"
        required
        maxLength={50}
        value={loginId}
        onChange={(event) => setLoginId(event.target.value)}
      />

      <LabeledField
        label="비밀번호"
        id="password"
        name="password"
        type="password"
        autoComplete="current-password"
        required
        maxLength={128}
        value={password}
        onChange={(event) => setPassword(event.target.value)}
      />

      {login.isError && (
        <ErrorText className="text-sm">
          {login.error.message}
        </ErrorText>
      )}

      <button
        type="submit"
        disabled={login.isPending}
        className={cn(buttonsVariant(), 'w-full')}
      >
        {login.isPending ? '로그인 중…' : '로그인'}
      </button>
    </form>
  )
}

export default LoginForm
