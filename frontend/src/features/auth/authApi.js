import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { http } from '@/shared/lib/http.js'

const meQuery = {
  queryKey: ['me'],
  queryFn: async () => {
    const response = await http.get('/me')
    return response.data
  },
}

export function useMe() {
  return useQuery(meQuery)
}

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({loginId, password}) => http.post('/auth/login',{loginId, password}),
    onSuccess: () => queryClient.fetchQuery(meQuery),
  })
}

export function useLogout() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => http.post('/auth/logout'),
    onSuccess: () => queryClient.clear(),
  })
}
