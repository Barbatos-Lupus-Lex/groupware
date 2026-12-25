import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { http } from '@/shared/lib/http.js'

export const documentKeys = {
  mine: ['documents', 'mine'],
  mineSummary: ['documents', 'mine', 'summary'],
  pendingApprovals: ['documents', 'pending-approvals'],
  view: (documentId) => ['documents', 'view', documentId],
  draft: (documentId) => ['documents', 'draft', documentId],
  approvalLinePreview: (documentId) => ['documents', 'approval-line-preview', documentId],
}

export function usePendingApprovals(pageNumber) {
  return useQuery({
    queryKey: [...documentKeys.pendingApprovals, pageNumber],
    queryFn: async () => {
      const response = await http.get('/approvals/pending', { params: { page: pageNumber - 1 } })
      return response.data
    },
    placeholderData: keepPreviousData,
  })
}

export function useMyDocuments(pageNumber) {
  return useQuery({
    queryKey: [...documentKeys.mine, pageNumber],
    queryFn: async () => {
      const response = await http.get('/documents/mine', { params: { page: pageNumber - 1 } })
      return response.data
    },
    placeholderData: keepPreviousData,
  })
}

export function useMyDocumentSummary() {
  return useQuery({
    queryKey: documentKeys.mineSummary,
    queryFn: async () => {
      const response = await http.get('/documents/mine/summary')
      return response.data
    },
  })
}

export function useDocument(documentId) {
  const queryClient = useQueryClient()
  return useQuery({
    queryKey: documentKeys.view(documentId),
    queryFn: async () => {
      const response = await http.get(`/documents/${documentId}`)
      queryClient.invalidateQueries({ queryKey: documentKeys.pendingApprovals })
      return response.data
    },
    enabled: documentId !== null,
  })
}

export function useProcessApproval(documentId) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async ({ action, submissionRound, opinion }) => {
      const response = await http.post(`/documents/${documentId}/${action}`, { submissionRound, opinion })
      return response.data
    },
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: documentKeys.view(documentId) }),
        queryClient.invalidateQueries({ queryKey: documentKeys.pendingApprovals }),
        queryClient.invalidateQueries({ queryKey: documentKeys.mine }),
      ]),
    onError: () => {
      queryClient.invalidateQueries({ queryKey: documentKeys.view(documentId) })
    },
  })
}

export function useWithdrawDocument() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async ({ documentId, submissionRound }) => {
      const response = await http.post(`/documents/${documentId}/withdraw`, { submissionRound })
      return response.data
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: documentKeys.mine }),
    onError: (error, { documentId }) => {
      queryClient.invalidateQueries({ queryKey: documentKeys.view(documentId) })
      queryClient.invalidateQueries({ queryKey: documentKeys.mine })
    },
  })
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

export function useDraft(documentId) {
  return useQuery({
    queryKey: documentKeys.draft(documentId),
    queryFn: async () => {
      const response = await http.get(`/documents/${documentId}/draft`)
      return response.data
    },
    enabled: documentId !== null,
    staleTime: Infinity,
    gcTime: 0,
  })
}

export function useApprovalLinePreview(documentId) {
  return useQuery({
    queryKey: documentKeys.approvalLinePreview(documentId),
    queryFn: async () => {
      const response = await http.get(`/documents/${documentId}/approval-line-preview`)
      return response.data
    },
    staleTime: Infinity,
    gcTime: 0,
  })
}

export function useUpdateDraft(documentId) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async (draft) => {
      const response = await http.put(`/documents/${documentId}`, draft)
      return response.data
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: documentKeys.mine }),
  })
}

export function useSubmitDocument(documentId, documentStatus) {
  const queryClient = useQueryClient()
  const action = documentStatus === 'REJECTED' ? 'resubmit' : 'submit'
  return useMutation({
    mutationFn: async (version) => {
      const response = await http.post(`/documents/${documentId}/${action}`, { version })
      return response.data
    },
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: documentKeys.view(documentId) })
      return Promise.all([
        queryClient.invalidateQueries({ queryKey: documentKeys.mine }),
        queryClient.invalidateQueries({ queryKey: documentKeys.pendingApprovals }),
      ])
    },
  })
}
