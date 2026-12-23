import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { http, meKey } from '@/shared/lib/http.js'

const EXTEND_INTERVAL = 5 * 60 * 1000

const meQuery = {
  queryKey: meKey,
  queryFn: async () => {
    const response = await http.get('/me')
    return response.data
  },
}

export function useMe() {
  return useQuery(meQuery)
}

export function useExtendLogin() {
  const queryClient = useQueryClient()

  return function extendLogin() {
    const { dataUpdatedAt, errorUpdatedAt } = queryClient.getQueryState(meKey)
    const lastCheckedAt = Math.max(dataUpdatedAt, errorUpdatedAt)

    if (Date.now() - lastCheckedAt >= EXTEND_INTERVAL) {
      queryClient.invalidateQueries({ queryKey: meKey }, { cancelRefetch: false })
    }
  }
}

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({loginId, password}) => http.post('/auth/login',{loginId, password}),
    onSuccess: async () => {
      await queryClient.fetchQuery(meQuery)
      queryClient.refetchQueries({
        type: 'active',
        predicate: (query) => query.state.status === 'error',
      })
    },
  })
}

export function useLogout() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => http.post('/auth/logout'),
    onSuccess: () => queryClient.clear(),
  })
}
