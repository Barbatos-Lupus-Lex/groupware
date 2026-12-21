import { useRouteError } from 'react-router'

function PageErrorBoundary() {
  const error = useRouteError()

  return (
    <section>
      <h1 className="text-2xl font-semibold">화면을 표시하지 못했습니다.</h1>
      <p className="mt-2 text-ink-mut">다른 메뉴로 이동하거나 잠시 후 다시 시도해 주세요.</p>
      {import.meta.env.DEV && error instanceof Error && (
        <pre className="mt-8 overflow-x-auto text-xs text-ink-mut">{error.stack}</pre>
      )}
    </section>
  )
}

export default PageErrorBoundary
