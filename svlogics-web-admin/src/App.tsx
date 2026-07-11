import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Toaster } from 'react-hot-toast'
import { useEffect } from 'react'
import { useAuthStore } from './store/authStore'
import api from './lib/api'

import AdminLayout from './layouts/AdminLayout'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import UsersPage from './pages/UsersPage'
import CoursesPage from './pages/CoursesPage'
import AuditPage from './pages/AuditPage'

const queryClient = new QueryClient({
  defaultOptions: { queries: { retry: 1, staleTime: 1000 * 60 * 2 } },
})

function AuthInitializer() {
  const { setUser } = useAuthStore()
  useEffect(() => {
    api.get('/api/v1/auth/me')
      .then(res => {
        const user = res.data
        if (['ADMIN', 'SUPER_ADMIN'].includes(user.role)) {
          setUser(user)
        } else {
          setUser(null)
        }
      })
      .catch(() => setUser(null))
  }, [])
  return null
}

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user } = useAuthStore()
  if (!user) return <Navigate to="/login" replace />
  if (!['ADMIN', 'SUPER_ADMIN'].includes(user.role)) return <Navigate to="/login" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <AuthInitializer />
        <Toaster
          position="top-right"
          toastOptions={{
            style: { background: '#16162a', color: '#f1f5f9', border: '1px solid #1e1e38', borderRadius: '10px', fontSize: '13px' },
          }}
        />
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            element={
              <ProtectedRoute>
                <AdminLayout />
              </ProtectedRoute>
            }
          >
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/users"     element={<UsersPage />} />
            <Route path="/courses"   element={<CoursesPage />} />
            <Route path="/audit"     element={<AuditPage />} />
            <Route path="/settings"  element={<DashboardPage />} />
            <Route index             element={<Navigate to="/dashboard" replace />} />
          </Route>
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  )
}
