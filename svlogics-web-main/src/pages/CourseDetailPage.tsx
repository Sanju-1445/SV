import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { courseApi, enrollmentApi, paymentApi } from '../services/api'
import { useAuthStore } from '../store/authStore'
import LoadingSpinner from '../components/LoadingSpinner'
import { Clock, PlayCircle, CheckCircle2, Lock, ShoppingCart, BookOpen, ChevronDown, ChevronRight } from 'lucide-react'
import { useState } from 'react'
import toast from 'react-hot-toast'

function formatDuration(s: number) {
  const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60)
  return h > 0 ? `${h}h ${m}m` : `${m}m`
}

export default function CourseDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { user } = useAuthStore()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [expandedSections, setExpandedSections] = useState<Set<string>>(new Set())

  const { data: courseData, isLoading } = useQuery({
    queryKey: ['course', id],
    queryFn: () => courseApi.get(id!),
    enabled: !!id,
  })

  const { data: enrolledData } = useQuery({
    queryKey: ['enrolled', id],
    queryFn: () => enrollmentApi.checkEnrolled(id!),
    enabled: !!id && !!user,
  })

  const course = courseData?.data
  const isEnrolled = enrolledData?.data?.enrolled ?? false
  const isFree = !course?.price || Number(course.price) === 0

  const purchaseMutation = useMutation({
    mutationFn: async () => {
      if (isFree) {
        // Free course: create order with amount 0 then immediately mock-pay
        const order = await paymentApi.createOrder({ courseId: id!, amount: 0 })
        await paymentApi.mockPay(order.data.id)
      } else {
        const order = await paymentApi.createOrder({ courseId: id!, amount: Number(course!.price) })
        await paymentApi.mockPay(order.data.id)
      }
    },
    onSuccess: () => {
      toast.success('Enrolled successfully! 🎉')
      qc.invalidateQueries({ queryKey: ['enrolled', id] })
    },
    onError: () => toast.error('Failed to enroll. Please try again.'),
  })

  const handleEnroll = () => {
    if (!user) { navigate('/login'); return }
    purchaseMutation.mutate()
  }

  const toggleSection = (sectionId: string) => {
    setExpandedSections(prev => {
      const next = new Set(prev)
      next.has(sectionId) ? next.delete(sectionId) : next.add(sectionId)
      return next
    })
  }

  if (isLoading) return <LoadingSpinner />
  if (!course) return <div className="text-center py-20 text-gray-500">Course not found</div>

  return (
    <div className="animate-fade-in">
      {/* ── Hero ── */}
      <div className="bg-surface-card border-b border-surface-border">
        <div className="container-xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
          <div className="grid lg:grid-cols-3 gap-10">
            <div className="lg:col-span-2">
              <h1 className="text-3xl md:text-4xl font-bold text-white leading-tight mb-4">
                {course.title}
              </h1>
              {course.description && (
                <p className="text-gray-400 text-lg leading-relaxed mb-6">{course.description}</p>
              )}
              <div className="flex flex-wrap items-center gap-4 text-sm text-gray-500">
                <span className="flex items-center gap-1.5">
                  <BookOpen size={14} className="text-brand-400" />
                  {course.totalLectures} lectures
                </span>
                {course.totalDurationSeconds > 0 && (
                  <span className="flex items-center gap-1.5">
                    <Clock size={14} className="text-brand-400" />
                    {formatDuration(course.totalDurationSeconds)} total
                  </span>
                )}
              </div>
            </div>

            {/* Enroll Card */}
            <div className="lg:col-span-1">
              <div className="card p-6 sticky top-24 shadow-card-hover">
                {course.thumbnailUrl && (
                  <img
                    src={course.thumbnailUrl}
                    alt={course.title}
                    className="w-full h-40 object-cover rounded-xl mb-5 bg-surface-border"
                  />
                )}
                <div className="mb-5">
                  <div className="text-3xl font-bold text-white mb-1">
                    {isFree ? (
                      <span className="text-green-400">Free</span>
                    ) : (
                      <>₹{Number(course.price).toLocaleString('en-IN')}</>
                    )}
                  </div>
                </div>

                {isEnrolled ? (
                  <button
                    onClick={() => navigate(`/learn/${course.id}`)}
                    className="btn btn-primary w-full btn-lg"
                  >
                    <PlayCircle size={18} /> Continue Learning
                  </button>
                ) : (
                  <button
                    id="enroll-btn"
                    onClick={handleEnroll}
                    disabled={purchaseMutation.isPending}
                    className="btn btn-primary w-full btn-lg"
                  >
                    {purchaseMutation.isPending ? (
                      <span className="flex items-center gap-2"><div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" /> Processing…</span>
                    ) : isFree ? (
                      <><BookOpen size={18} /> Enroll for Free</>
                    ) : (
                      <><ShoppingCart size={18} /> Buy Now</>
                    )}
                  </button>
                )}

                <ul className="mt-5 space-y-2 text-sm text-gray-400">
                  <li className="flex items-center gap-2"><CheckCircle2 size={13} className="text-green-400" /> Full lifetime access</li>
                  <li className="flex items-center gap-2"><CheckCircle2 size={13} className="text-green-400" /> Certificate on completion</li>
                  <li className="flex items-center gap-2"><CheckCircle2 size={13} className="text-green-400" /> Access on all devices</li>
                </ul>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* ── Curriculum ── */}
      <div className="container-xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
        <h2 className="text-2xl font-bold text-white mb-6">Course Content</h2>
        <div className="text-sm text-gray-500 mb-6">
          {course.sections?.length ?? 0} sections • {course.totalLectures} lectures •{' '}
          {course.totalDurationSeconds > 0 ? formatDuration(course.totalDurationSeconds) : 'Self-paced'}
        </div>

        <div className="space-y-2 max-w-3xl">
          {(course.sections ?? []).map((section) => {
            const isOpen = expandedSections.has(section.id)
            return (
              <div key={section.id} className="card overflow-hidden">
                <button
                  onClick={() => toggleSection(section.id)}
                  className="w-full flex items-center justify-between p-4 hover:bg-surface-hover transition-colors text-left"
                >
                  <div className="flex items-center gap-3">
                    {isOpen ? <ChevronDown size={16} className="text-brand-400" /> : <ChevronRight size={16} className="text-gray-500" />}
                    <span className="font-medium text-white text-sm">{section.title}</span>
                    <span className="text-xs text-gray-600">{section.lectures?.length ?? 0} lectures</span>
                  </div>
                </button>

                {isOpen && (
                  <div className="border-t border-surface-border divide-y divide-surface-border animate-slide-up">
                    {(section.lectures ?? []).map((lecture) => (
                      <div key={lecture.id} className="flex items-center gap-3 px-4 py-3 text-sm">
                        {lecture.isPreview || isEnrolled ? (
                          <PlayCircle size={14} className="text-brand-400 shrink-0" />
                        ) : (
                          <Lock size={14} className="text-gray-600 shrink-0" />
                        )}
                        <span className={lecture.isPreview || isEnrolled ? 'text-gray-300' : 'text-gray-500'}>
                          {lecture.title}
                        </span>
                        {lecture.isPreview && (
                          <span className="ml-auto badge-brand text-xs">Preview</span>
                        )}
                        {lecture.durationSeconds > 0 && (
                          <span className="ml-auto text-xs text-gray-600">{formatDuration(lecture.durationSeconds)}</span>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
