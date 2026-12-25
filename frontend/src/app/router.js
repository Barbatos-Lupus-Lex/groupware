import { createBrowserRouter } from 'react-router'
import RootLayout from '@/layouts/RootLayout.jsx'
import RootErrorBoundary from '@/layouts/RootErrorBoundary.jsx'
import RequireAuth from '@/layouts/RequireAuth.jsx'
import AppLayout from '@/layouts/AppLayout.jsx'
import PageErrorBoundary from '@/layouts/PageErrorBoundary.jsx'
import LoginPage from '@/features/auth/LoginPage.jsx'
import DashboardPage from '@/features/document/DashboardPage.jsx'
import PendingApprovalsPage from '@/features/document/PendingApprovalsPage.jsx'
import MyDocumentsPage from '@/features/document/MyDocumentsPage.jsx'
import NewDocumentPage from '@/features/document/NewDocumentPage.jsx'
import DocumentPage from '@/features/document/DocumentPage.jsx'
import EditDocumentPage from '@/features/document/EditDocumentPage.jsx'

export const router = createBrowserRouter([
  {
    path: '/',
    Component: RootLayout,
    ErrorBoundary: RootErrorBoundary,
    children: [
      { path: 'login', Component: LoginPage },
      {
        Component: RequireAuth,
        children: [
          {
            Component: AppLayout,
            children: [
              {
                ErrorBoundary: PageErrorBoundary,
                children: [
                  { index: true, Component: DashboardPage },
                  { path: 'approvals/pending', Component: PendingApprovalsPage },
                  { path: 'documents/mine', Component: MyDocumentsPage },
                  { path: 'documents/new', Component: NewDocumentPage },
                  { path: 'documents/:documentId', Component: DocumentPage },
                  { path: 'documents/:documentId/edit', Component: EditDocumentPage },
                ],
              },
            ],
          },
        ],
      },
    ],
  },
])
