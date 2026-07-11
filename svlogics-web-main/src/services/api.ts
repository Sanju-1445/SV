import api from '../lib/api'
import type { AuthUser, Course, Category, Enrollment, Order, Page } from '../types'

// ── Auth ──────────────────────────────────────────────────────────────────

export const authApi = {
  signup: (data: { email: string; password: string; name: string }) =>
    api.post<AuthUser>('/api/v1/auth/signup', data),

  login: (data: { email: string; password: string }) =>
    api.post<AuthUser>('/api/v1/auth/login', data),

  logout: () => api.post('/api/v1/auth/logout'),

  me: () => api.get<AuthUser>('/api/v1/auth/me'),

  forgotPassword: (email: string) =>
    api.post('/api/v1/auth/forgot-password', { email }),

  resetPassword: (token: string, newPassword: string) =>
    api.post('/api/v1/auth/reset-password', { token, newPassword }),
}

// ── Courses ───────────────────────────────────────────────────────────────

export const courseApi = {
  browse: (params?: { categoryId?: string; search?: string; page?: number; size?: number }) =>
    api.get<Page<Course>>('/api/v1/courses', { params }),

  get: (id: string) => api.get<Course>(`/api/v1/courses/${id}`),

  getCategories: () => api.get<Category[]>('/api/v1/courses/categories'),

  getMyCourses: () => api.get<Course[]>('/api/v1/courses/my'),

  create: (data: { title: string; description: string; price: number; categoryId?: string }) =>
    api.post<Course>('/api/v1/courses', data),

  update: (id: string, data: Partial<Course>) =>
    api.put<Course>(`/api/v1/courses/${id}`, data),

  publish: (id: string) => api.post<Course>(`/api/v1/courses/${id}/publish`),

  addSection: (courseId: string, data: { title: string; position: number }) =>
    api.post(`/api/v1/courses/${courseId}/sections`, data),

  addLecture: (courseId: string, sectionId: string, data: {
    title: string; videoUrl?: string; durationSeconds: number; position: number; isPreview: boolean
  }) => api.post(`/api/v1/courses/${courseId}/sections/${sectionId}/lectures`, data),
}

// ── Enrollments ───────────────────────────────────────────────────────────

export const enrollmentApi = {
  getMyEnrollments: () => api.get<Enrollment[]>('/api/v1/enrollments/my'),

  getMyEnrollment: (courseId: string) =>
    api.get<Enrollment>(`/api/v1/enrollments/my/${courseId}`),

  checkEnrolled: (courseId: string) =>
    api.get<{ enrolled: boolean }>(`/api/v1/enrollments/check/${courseId}`),

  updateProgress: (courseId: string, lectureId: string, data: { watchedSeconds: number; completed: boolean }) =>
    api.put(`/api/v1/enrollments/my/${courseId}/lectures/${lectureId}/progress`, data),
}

// ── Payments ──────────────────────────────────────────────────────────────

export const paymentApi = {
  createOrder: (data: { courseId: string; amount: number }) =>
    api.post<Order>('/api/v1/payments/orders', data),

  mockPay: (orderId: string) =>
    api.post(`/api/v1/payments/orders/${orderId}/mock-pay`),

  getMyOrders: () => api.get<Order[]>('/api/v1/payments/orders/my'),
}
