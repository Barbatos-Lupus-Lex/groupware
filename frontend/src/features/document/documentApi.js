import { useMutation, useQueryClient } from '@tanstack/react-query'
import { http } from '@/shared/lib/http.js'

export const documentKeys = {
  mine: ['documents', 'mine'],
}

export function useCreateDraft() {
  const queryClient = useQueryClient() //캐시를 관리하는 객체를 꺼내는 함수이다.
  return useMutation({
    mutationFn: async (draft) => {
      const response = await http.post('/documents', draft)
      return response.data
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: documentKeys.mine }),
  })
}
