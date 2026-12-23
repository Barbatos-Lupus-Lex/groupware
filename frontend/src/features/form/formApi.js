import { useQuery } from '@tanstack/react-query'
import { http } from '@/shared/lib/http.js'

export const formKeys = {
  list: ['forms', 'list'],
  template: (formId) => ['forms', 'template', formId],
}

export function useForms() {
  return useQuery({
    queryKey: formKeys.list,
    queryFn: async () => {
      const response = await http.get('/forms')
      return response.data
    },
  })
}

export function useFormTemplate(formId) {
  return useQuery({
    queryKey: formKeys.template(formId),
    queryFn: async () => {
      const response = await http.get(`/forms/${formId}`)
      return response.data
    },
    enabled: formId !== null,
  })
}
