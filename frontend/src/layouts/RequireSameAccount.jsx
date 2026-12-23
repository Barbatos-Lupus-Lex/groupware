import { useEffect, useState } from 'react'

function RequireSameAccount({ loginId, children }) {
  const [firstLoginId] = useState(loginId)
  const isSameAccount = loginId === firstLoginId

  useEffect(() => {
    if (!isSameAccount) {
      window.location.replace('/')
    }
  }, [isSameAccount])

  if (!isSameAccount) {
    return null
  }
  return children
}

export default RequireSameAccount
