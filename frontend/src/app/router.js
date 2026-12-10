import {createBrowserRouter} from 'react-router'
import RootLayout from '@/layouts/RootLayout.jsx'
import LoginPage from '@/features/auth/LoginPage.jsx'
import RootErrorBoundary from "@/layouts/RootErrorBoundary.jsx";

export const router = createBrowserRouter([
  {
    path: '/',
    Component: RootLayout,
    ErrorBoundary: RootErrorBoundary,
    children: [
      {path: 'login', Component: LoginPage},
    ]
  }
])
