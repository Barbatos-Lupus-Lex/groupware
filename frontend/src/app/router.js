import {createBrowserRouter} from 'react-router'
import RootLayout from '@/layouts/RootLayout.jsx'
import LoginPage from '@/features/auth/LoginPage.jsx'

export const router = createBrowserRouter([
  {
    path: '/',
    Component: RootLayout,
    children: [
      {path: 'login', Component: LoginPage}, // 모든 화면의 바깥 틀. 자식은 그 안의 <Outlet /> 자리에 그려짐
    ]
  }
])
