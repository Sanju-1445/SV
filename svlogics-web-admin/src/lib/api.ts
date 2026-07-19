import axios from 'axios'

const api = axios.create({
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.response.use(
  (r) => r,
  async (error) => {
    if (error.response?.status === 401 && !error.config._retry) {
      error.config._retry = true
      try {
        await api.post('/api/v1/auth/refresh')
        return api(error.config)
      } catch {
        // Only redirect to login if we're NOT already there (prevents infinite reload loop)
        if (window.location.pathname !== '/login') {
          window.location.href = '/login'
        }
      }
    }
    return Promise.reject(error)
  }
)

export default api
