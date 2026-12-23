import { useEffect } from 'react'
import { useLogin } from '@/features/auth/authApi.js'
import LoginForm from '@/features/auth/LoginForm.jsx'
import Dialog from '@/shared/ui/Dialog.jsx'

function LoginDialog({ loginId }) {
  const login = useLogin()

  useEffect(() => {
    document.getElementById('password').focus()
  }, [])

  return (
    <Dialog
      title="다시 로그인해 주세요"
      closedby="none"
      onCancel={(event) => event.preventDefault()}
      className="backdrop:bg-surface"
    >
      <div>
        <p>로그인하면 하던 화면이 그대로 이어집니다.</p>
        <p className="text-sm text-ink-mut">다른 계정으로 로그인하면 하던 내용은 지워집니다.</p>
      </div>

      <LoginForm login={login} defaultLoginId={loginId} />
    </Dialog>
  )
}

export default LoginDialog
