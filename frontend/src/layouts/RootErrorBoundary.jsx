import {isRouteErrorResponse, Link, useRouteError} from 'react-router'

export default function RootErrorBoundary() {
  const error = useRouteError()
  const notFound = isRouteErrorResponse(error) && error.status === 404

  const title = notFound ? '페이지를 찾을 수 없습니다.' : '화면을 표시하지 못했습니다.'
  const message = notFound
    ? '주소가 잘못되었거나 없는 페이지입니다.'
    : '잠시 후 다시 시도해 주세요. 문제가 계속되면 관리자에게 문의해 주세요.'

  return (
    <main className="page py-16">
      <h1 className="text-2xl font-semibold">{title}</h1>
      <p className="mt-2 text-ink-mut">{message}</p>
      <Link to="/" className="mt-6 inline-block rounded-md bg-brand-600 px-4 py-2 text-base text-white hover:bg-brand-700">처음으로</Link>
      {import.meta.env.DEV && error instanceof Error && (
        <pre className="mt-8 overflow-x-auto text-xs text-ink-mut">{error.stack}</pre>
      )}
    </main>
  )
}
