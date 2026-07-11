import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  withCredentials: true, // send httpOnly cookies automatically
  headers: {
    'Content-Type': 'application/json',
  },
})

// Response interceptor — on 401, redirect to login
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error.response?.status

    if (status === 401) {
      // Try to refresh tokens once
      if (!error.config._retry) {
        error.config._retry = true
        try {
          await api.post('/api/v1/auth/refresh')
          return api(error.config)
        } catch {
          // Refresh failed — redirect to login
          window.location.href = '/login'
        }
      } else {
        window.location.href = '/login'
      }
    }

    return Promise.reject(error)
  }
)

export default api
