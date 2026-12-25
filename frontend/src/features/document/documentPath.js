export function documentPath(item) {
  if (item.documentStatus === 'DRAFT') {
    return `/documents/${item.documentId}/edit`
  }
  return `/documents/${item.documentId}`
}
