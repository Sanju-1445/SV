import { useQuery } from '@tanstack/react-query'
import { enrollmentApi } from '../services/api'
import { courseApi } from '../services/api'
import { useAuthStore } from '../store/authStore'
import { Link } from 'react-router-dom'
import LoadingSpinner from '../components/LoadingSpinner'
import { BookOpen, PlayCircle, Award, TrendingUp } from 'lucide-react'
import type { Course, Enrollment } from '../types'

export default function DashboardPage() {
  const { user } = useAuthStore()

  const { data: enrollmentsData, isLoading: enrollLoading } = useQuery({
    queryKey: ['my-enrollments'],
    queryFn: () => enrollmentApi.getMyEnrollments(),
  })

  const { data: myCoursesData, isLoading: coursesLoading } = useQuery({
    queryKey: ['my-instructor-courses'],
    queryFn: () => courseApi.getMyCourses(),
    enabled: user?.role === 'INSTRUCTOR',
  })

  const enrollments: Enrollment[] = enrollmentsData?.data ?? []
  const myCourses: Course[] = myCoursesData?.data ?? []

  if (enrollLoading) return <LoadingSpinner />

  return (
    <div className="container-xl mx-auto section animate-fade-in">
      {/* Header */}
      <div className="mb-10">
        <h1 className="text-3xl font-bold text-white">
          Welcome back{user?.email ? `, ${user.email.split('@')[0]}` : ''}! 👋
        </h1>
        <p className="text-gray-500 mt-2">Continue your learning journey</p>
      </div>

      {/* Stats row */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-10">
        {[
          { label: 'Enrolled Courses', value: enrollments.length, icon: BookOpen, color: 'text-brand-400' },
          { label: 'In Progress', value: enrollments.length, icon: PlayCircle, color: 'text-blue-400' },
          { label: 'Completed', value: 0, icon: Award, color: 'text-green-400' },
          { label: 'Avg. Progress', value: '0%', icon: TrendingUp, color: 'text-purple-400' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="card p-5">
            <Icon size={20} className={`${color} mb-3`} />
            <div className="text-2xl font-bold text-white">{value}</div>
            <div className="text-xs text-gray-500 mt-1">{label}</div>
          </div>
        ))}
      </div>

      {/* My Learning */}
      <section className="mb-12">
        <div className="flex items-center justify-between mb-6">
          <h2 className="text-xl font-bold text-white">My Learning</h2>
          <Link to="/courses" className="text-sm text-brand-400 hover:text-brand-300 transition-colors">
            Browse more →
          </Link>
        </div>

        {enrollments.length === 0 ? (
          <div className="card p-12 text-center">
            <BookOpen size={40} className="mx-auto text-gray-700 mb-4" />
            <h3 className="text-lg font-semibold text-white mb-2">No courses yet</h3>
            <p className="text-gray-500 text-sm mb-5">Start learning something new today!</p>
            <Link to="/courses" className="btn btn-primary">Explore Courses</Link>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {enrollments.map((enrollment) => (
              <EnrollmentCard key={enrollment.id} enrollment={enrollment} />
            ))}
          </div>
        )}
      </section>

      {/* Instructor courses */}
      {user?.role === 'INSTRUCTOR' && (
        <section>
          <div className="flex items-center justify-between mb-6">
            <h2 className="text-xl font-bold text-white">My Courses (Instructor)</h2>
            <Link to="/instructor/dashboard" className="text-sm text-brand-400 hover:text-brand-300 transition-colors">
              Instructor Dashboard →
            </Link>
          </div>
          {coursesLoading ? <LoadingSpinner size="sm" /> : (
            myCourses.length === 0 ? (
              <div className="card p-8 text-center">
                <p className="text-gray-500">You haven't created any courses yet.</p>
                <Link to="/instructor/courses/new" className="btn btn-primary mt-4">Create Course</Link>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                {myCourses.map(course => (
                  <Link key={course.id} to={`/instructor/courses/${course.id}`} className="card-hover p-5">
                    <h3 className="font-semibold text-white text-sm mb-2 line-clamp-2">{course.title}</h3>
                    <div className="flex items-center gap-2">
                      <span className={`badge ${
                        course.status === 'PUBLISHED' ? 'badge-green' :
                        course.status === 'DRAFT' ? 'badge-gray' : 'badge-yellow'
                      }`}>{course.status}</span>
                      <span className="text-xs text-gray-500">{course.totalLectures} lectures</span>
                    </div>
                  </Link>
                ))}
              </div>
            )
          )}
        </section>
      )}
    </div>
  )
}

function EnrollmentCard({ enrollment }: { enrollment: Enrollment }) {
  return (
    <Link to={`/learn/${enrollment.courseId}`} className="card-hover p-5">
      <div className="w-10 h-10 rounded-xl bg-gradient-brand flex items-center justify-center mb-4 shadow-glow">
        <PlayCircle size={18} className="text-white" />
      </div>
      <h3 className="font-semibold text-white text-sm mb-1">Course ID</h3>
      <p className="text-xs text-gray-500 mb-3">{enrollment.courseId}</p>
      <div className="w-full bg-surface-border rounded-full h-1.5">
        <div className="bg-gradient-brand h-1.5 rounded-full" style={{ width: '0%' }} />
      </div>
      <p className="text-xs text-gray-600 mt-1.5">0% complete</p>
    </Link>
  )
}
