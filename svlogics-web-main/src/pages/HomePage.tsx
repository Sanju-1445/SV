import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { courseApi } from '../services/api'
import CourseCard from '../components/CourseCard'
import LoadingSpinner from '../components/LoadingSpinner'
import { ArrowRight, BookOpen, Users, Award, Zap, TrendingUp, Code2, Palette, Briefcase } from 'lucide-react'

const STATS = [
  { label: 'Students', value: '50K+', icon: Users },
  { label: 'Courses', value: '200+', icon: BookOpen },
  { label: 'Instructors', value: '80+', icon: Award },
  { label: 'Completion Rate', value: '94%', icon: TrendingUp },
]

const CATEGORY_ICONS = [
  { name: 'Development', icon: Code2, color: 'from-blue-600 to-indigo-700' },
  { name: 'Design', icon: Palette, color: 'from-purple-600 to-pink-700' },
  { name: 'Business', icon: Briefcase, color: 'from-green-600 to-emerald-700' },
  { name: 'Marketing', icon: Zap, color: 'from-orange-600 to-amber-700' },
]

export default function HomePage() {
  const { data: coursesData, isLoading } = useQuery({
    queryKey: ['courses', 'featured'],
    queryFn: () => courseApi.browse({ size: 8 }),
  })

  const courses = coursesData?.data?.content ?? []

  return (
    <div className="animate-fade-in">
      {/* ── Hero ───────────────────────────────────────────────────── */}
      <section className="relative min-h-[85vh] flex items-center section overflow-hidden">
        {/* Background glow orbs */}
        <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-brand-700/20 rounded-full blur-3xl pointer-events-none" />
        <div className="absolute bottom-1/4 right-1/4 w-80 h-80 bg-purple-700/15 rounded-full blur-3xl pointer-events-none" />

        <div className="container-xl relative z-10 text-center mx-auto">
          <div className="inline-flex items-center gap-2 badge-brand px-4 py-2 mb-6 animate-slide-up">
            <Zap size={12} className="text-brand-400" />
            <span className="text-xs font-medium">India's fastest-growing learning platform</span>
          </div>

          <h1 className="text-5xl md:text-7xl font-extrabold text-white leading-tight tracking-tight mb-6 animate-slide-up">
            Learn from the{' '}
            <span className="bg-gradient-brand bg-clip-text text-transparent">
              best minds
            </span>
            <br />in the industry
          </h1>

          <p className="text-lg md:text-xl text-gray-400 max-w-2xl mx-auto mb-10 animate-slide-up leading-relaxed">
            Master in-demand skills with expert-led courses. Real projects, real mentors, real career growth.
          </p>

          <div className="flex flex-col sm:flex-row gap-4 justify-center animate-slide-up">
            <Link to="/courses" className="btn btn-primary btn-lg">
              Explore Courses <ArrowRight size={18} />
            </Link>
            <Link to="/signup" className="btn btn-secondary btn-lg">
              Start for Free
            </Link>
          </div>

          {/* Stats */}
          <div className="grid grid-cols-2 md:grid-cols-4 gap-6 mt-20 animate-fade-in">
            {STATS.map(({ label, value, icon: Icon }) => (
              <div key={label} className="glass p-5 text-center">
                <Icon className="mx-auto mb-2 text-brand-400" size={20} />
                <div className="text-2xl font-bold text-white">{value}</div>
                <div className="text-xs text-gray-500 mt-1">{label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* ── Categories ─────────────────────────────────────────────── */}
      <section className="section bg-surface-card border-y border-surface-border">
        <div className="container-xl mx-auto">
          <h2 className="text-2xl font-bold text-white text-center mb-10">
            Browse Top Categories
          </h2>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {CATEGORY_ICONS.map(({ name, icon: Icon, color }) => (
              <Link
                key={name}
                to={`/courses?search=${name}`}
                className="card-hover p-6 flex flex-col items-center gap-3 text-center group"
              >
                <div className={`w-12 h-12 rounded-xl bg-gradient-to-br ${color} flex items-center justify-center shadow-glow group-hover:scale-110 transition-transform`}>
                  <Icon size={22} className="text-white" />
                </div>
                <span className="text-sm font-medium text-gray-200 group-hover:text-white transition-colors">{name}</span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* ── Featured Courses ───────────────────────────────────────── */}
      <section className="section">
        <div className="container-xl mx-auto">
          <div className="flex items-end justify-between mb-10">
            <div>
              <h2 className="text-3xl font-bold text-white">Featured Courses</h2>
              <p className="text-gray-500 mt-2">Handpicked by our experts</p>
            </div>
            <Link to="/courses" className="btn btn-secondary btn-sm hidden sm:flex">
              View all <ArrowRight size={14} />
            </Link>
          </div>

          {isLoading ? (
            <LoadingSpinner />
          ) : courses.length === 0 ? (
            <div className="text-center py-20">
              <BookOpen size={48} className="mx-auto text-gray-700 mb-4" />
              <p className="text-gray-500">No courses available yet. Check back soon!</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-5">
              {courses.map((course) => (
                <CourseCard key={course.id} course={course} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* ── CTA ────────────────────────────────────────────────────── */}
      <section className="section">
        <div className="container-xl mx-auto">
          <div className="relative rounded-3xl overflow-hidden bg-gradient-to-br from-brand-900 via-brand-800 to-purple-900 p-12 text-center shadow-glow-lg">
            <div className="absolute inset-0 bg-gradient-brand opacity-10" />
            <div className="relative z-10">
              <h2 className="text-3xl md:text-4xl font-bold text-white mb-4">
                Ready to start learning?
              </h2>
              <p className="text-brand-200 mb-8 max-w-lg mx-auto">
                Join thousands of learners building real skills every day.
              </p>
              <Link to="/signup" className="btn btn-primary btn-lg">
                Create Free Account <ArrowRight size={18} />
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
