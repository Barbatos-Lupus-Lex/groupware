import {useNavigate} from 'react-router'
import {useLogout, useMe} from "@/features/auth/authApi.js";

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

      <button type="button" onClick={handleLogout} disabled={logout.isPending} className="mt-6 rounded-md border border-line-strong bg-white px-4 py-2 text-base disabled:opacity-50">
        {logout.isPending ? '로그아웃 중...' : "로그아웃"}
      </button>

      {logout.isError && (
        <p role="alert" className="mt-2 text-red-700">
          {logout.error.message}
        </p>
      )}
    </main>
  )
}

export default HomePage
