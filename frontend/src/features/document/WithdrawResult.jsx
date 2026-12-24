import { Link } from 'react-router'
import ErrorText from '@/shared/ui/ErrorText.jsx'

function WithdrawResult({ withdrawDocument }) {
  const { variables, error, isSuccess, isError } = withdrawDocument

  if (isSuccess) {
    return (
      <p className="wrap-anywhere">
        <span className="font-semibold">{variables.title}</span> 문서를 회수했습니다.{' '}
        <Link to={`/documents/${variables.documentId}/edit`} className="underline">
          이어 쓰기로 이동
        </Link>
      </p>
    )
  }

  if (isError) {
    return (
      <div className="wrap-anywhere">
        <ErrorText>
          <span className="font-semibold">{variables.title}</span> 문서를 회수하지 못했습니다. {error.message}
        </ErrorText>
        {error.status === 0 && <p>이미 회수되었을 수 있습니다.</p>}
      </div>
    )
  }

  return null
}

export default WithdrawResult
