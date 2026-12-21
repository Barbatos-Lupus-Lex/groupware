import { Navigate } from 'react-router'

function IndexRedirect() {
  return <Navigate to="/approvals/pending" replace />
}

export default IndexRedirect
