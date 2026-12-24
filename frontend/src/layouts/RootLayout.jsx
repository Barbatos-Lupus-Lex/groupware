import { Outlet, ScrollRestoration } from 'react-router'

function RootLayout() {
  return (
    <>
      <Outlet />
      <ScrollRestoration />
    </>
  )
}

export default RootLayout
