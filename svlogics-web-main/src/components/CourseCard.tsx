import type { Course } from '../types'
import { Link } from 'react-router-dom'
import { Clock, Users, Star } from 'lucide-react'

interface Props { course: Course }

function formatDuration(seconds: number): string {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  if (h > 0) return `${h}h ${m}m`
  return `${m}m`
}

export default function CourseCard({ course }: Props) {
  const isFree = !course.price || course.price === 0

  return (
    <Link to={`/courses/${course.id}`} className="course-card group">
      {/* Thumbnail */}
      <div className="relative overflow-hidden h-44 bg-surface-border">
        {course.thumbnailUrl ? (
          <img
            src={course.thumbnailUrl}
            alt={course.title}
            className="course-card-img group-hover:scale-105 transition-transform duration-500"
          />
        ) : (
          <div className="w-full h-full bg-gradient-to-br from-brand-900 to-brand-950 flex items-center justify-center">
            <span className="text-4xl font-bold text-brand-700">{course.title[0]}</span>
          </div>
        )}
        <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-300" />
        <div className="absolute top-3 right-3">
          {isFree
            ? <span className="badge-green">Free</span>
            : <span className="badge-brand">₹{Number(course.price).toLocaleString('en-IN')}</span>
          }
        </div>
      </div>

      {/* Body */}
      <div className="course-card-body">
        <h3 className="font-semibold text-white text-sm leading-snug line-clamp-2 group-hover:text-brand-300 transition-colors">
          {course.title}
        </h3>

        {course.description && (
          <p className="text-xs text-gray-500 line-clamp-2">{course.description}</p>
        )}

        {/* Meta */}
        <div className="flex items-center gap-3 text-xs text-gray-500 mt-auto pt-2 border-t border-surface-border">
          <span className="flex items-center gap-1">
            <Clock size={11} />
            {course.totalDurationSeconds > 0 ? formatDuration(course.totalDurationSeconds) : 'Self-paced'}
          </span>
          <span className="flex items-center gap-1">
            <Users size={11} />
            {course.totalLectures} lectures
          </span>
          <span className="flex items-center gap-1 ml-auto text-yellow-400">
            <Star size={11} fill="currentColor" />
            <span className="text-gray-400">New</span>
          </span>
        </div>
      </div>
    </Link>
  )
}
