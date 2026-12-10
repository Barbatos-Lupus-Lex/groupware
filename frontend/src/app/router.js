import { createBrowserRouter } from 'react-router'
import RootLayout from '@/layouts/RootLayout.jsx'
import RootErrorBoundary from '@/layouts/RootErrorBoundary.jsx'
import RequireAuth from '@/layouts/RequireAuth.jsx'
import LoginPage from '@/features/auth/LoginPage.jsx'
import HomePage from '@/features/home/HomePage.jsx'

export const router = createBrowserRouter([
  {
    path: '/',
    Component: RootLayout,
    ErrorBoundary: RootErrorBoundary,
    children: [
      {path: 'login', Component: LoginPage},
      {
        Component: RequireAuth,
        children: [
          {index: true, Component: HomePage},
        ],
      },
    ],
  },
])
