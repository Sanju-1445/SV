import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface AdminUser {
  userId: string
  email: string
  role: string
}

interface AuthState {
  user: AdminUser | null
  isLoading: boolean
  setUser: (user: AdminUser | null) => void
  setLoading: (v: boolean) => void
  logout: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      user: null,
      isLoading: true,
      setUser: (user) => set({ user, isLoading: false }),
      setLoading: (isLoading) => set({ isLoading }),
      logout: () => set({ user: null }),
    }),
    {
      name: 'svlogics-admin-auth',
      partialize: (s) => ({ user: s.user }),
      // Set isLoading=false after Zustand rehydrates from localStorage
      onRehydrateStorage: () => (state) => {
        if (state) state.isLoading = false
      },
    }
  )
)
