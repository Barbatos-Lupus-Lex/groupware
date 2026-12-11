import {Outlet} from "react-router";
import {useMe} from "@/features/auth/authApi.js"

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
        <p role="alert" className="text-red-700">
          {me.error.message}
        </p>
        <button type="button" onClick={()=>me.refetch()} className="mt-4 rounded-md bg-brand-600 px-4 py-2 text-base text-white hover:bg-brand-700">
          다시 시도
        </button>
      </main>
    )
  }
  return <Outlet />
}

export default RequireAuth
