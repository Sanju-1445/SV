export type UserRole = 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' | 'SUPER_ADMIN'
export type UserStatus = 'ACTIVE' | 'SUSPENDED' | 'DELETED'
export type CourseStatus = 'DRAFT' | 'PENDING_REVIEW' | 'PUBLISHED' | 'ARCHIVED'
export type OrderStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED'

export interface AuthUser {
  userId: string
  email: string
  role: UserRole
  status: UserStatus
  message: string
}

export interface Course {
  id: string
  instructorId: string
  title: string
  description: string
  price: number
  status: CourseStatus
  categoryId: string | null
  thumbnailUrl: string | null
  totalLectures: number
  totalDurationSeconds: number
  sections: Section[]
  createdAt: string
}

export interface Section {
  id: string
  title: string
  position: number
  lectures: Lecture[]
}

export interface Lecture {
  id: string
  title: string
  videoUrl: string | null
  durationSeconds: number
  position: number
  type: string
  isPreview: boolean
}

export interface Category {
  id: string
  name: string
  parentId: string | null
}

export interface Enrollment {
  id: string
  userId: string
  courseId: string
  purchasedAt: string
  accessExpiry: string | null
}

export interface Order {
  id: string
  userId: string
  courseId: string
  amount: number
  status: OrderStatus
  createdAt: string
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}
