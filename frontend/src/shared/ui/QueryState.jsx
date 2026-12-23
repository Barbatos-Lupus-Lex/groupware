import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function QueryState({ query, loadingText }) {
  if (query.isPending) {
    return <p className="text-ink-mut">{loadingText}</p>
  }

  if (query.isLoadingError) {
    return (
      <div>
        <ErrorText>{query.error.message}</ErrorText>
        <button
          type="button"
          onClick={() => query.refetch()}
          className={cn(buttonsVariant({ intent: 'secondary' }), 'mt-4')}
        >
          다시 시도
        </button>
      </div>
    )
  }

  return null
}

export default QueryState
