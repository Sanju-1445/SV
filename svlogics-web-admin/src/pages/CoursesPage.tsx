import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import api from '../lib/api'
import { CheckCircle, Archive, ChevronLeft, ChevronRight } from 'lucide-react'
import toast from 'react-hot-toast'

const STATUS_BADGE: Record<string, string> = {
  PUBLISHED: 'badge-green',
  DRAFT: 'badge-gray',
  ARCHIVED: 'badge-red',
  PENDING_REVIEW: 'badge-yellow',
}

export default function CoursesPage() {
  const [page, setPage] = useState(0)
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['admin-courses', page],
    queryFn: () => api.get('/api/v1/admin/courses', { params: { page, size: 20 } }),
    placeholderData: (prev) => prev,
  })

  const statusMutation = useMutation({
    mutationFn: ({ courseId, status }: { courseId: string; status: string }) =>
      api.patch(`/api/v1/admin/courses/${courseId}/status`, null, { params: { status } }),
    onSuccess: () => {
      toast.success('Course status updated')
      qc.invalidateQueries({ queryKey: ['admin-courses'] })
    },
    onError: () => toast.error('Failed to update status'),
  })

  const courses = data?.data?.content ?? []
  const totalPages = data?.data?.totalPages ?? 1

  return (
    <div className="p-8 animate-fade-in">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-white">Course Moderation</h1>
        <p className="text-gray-500 text-sm mt-1">Review, approve, and manage platform courses</p>
      </div>

      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="border-b border-admin-border bg-admin-surface/50">
              <tr>
                <th className="th">Title</th>
                <th className="th">Instructor</th>
                <th className="th">Price</th>
                <th className="th">Status</th>
                <th className="th">Lectures</th>
                <th className="th">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                Array.from({ length: 8 }).map((_, i) => (
                  <tr key={i} className="border-b border-admin-border">
                    {Array.from({ length: 6 }).map((_, j) => (
                      <td key={j} className="td"><div className="h-4 skeleton rounded w-20" /></td>
                    ))}
                  </tr>
                ))
              ) : courses.length === 0 ? (
                <tr><td colSpan={6} className="td text-center py-12 text-gray-600">No courses found</td></tr>
              ) : (
                courses.map((c: any) => (
                  <tr key={c.id} className="table-row">
                    <td className="td">
                      <p className="font-medium text-gray-200 max-w-[200px] truncate">{c.title}</p>
                    </td>
                    <td className="td text-gray-500 font-mono text-xs">{c.instructorId?.slice(0, 8)}…</td>
                    <td className="td">
                      {!c.price || c.price === 0
                        ? <span className="badge-green">Free</span>
                        : <span className="text-gray-300">₹{Number(c.price).toLocaleString('en-IN')}</span>
                      }
                    </td>
                    <td className="td">
                      <span className={STATUS_BADGE[c.status] ?? 'badge-gray'}>{c.status}</span>
                    </td>
                    <td className="td text-gray-500">{c.totalLectures}</td>
                    <td className="td">
                      <div className="flex gap-2">
                        {c.status !== 'PUBLISHED' && (
                          <button
                            onClick={() => statusMutation.mutate({ courseId: c.id, status: 'PUBLISHED' })}
                            disabled={statusMutation.isPending}
                            className="btn btn-sm btn-primary gap-1"
                          >
                            <CheckCircle size={12} /> Approve
                          </button>
                        )}
                        {c.status !== 'ARCHIVED' && (
                          <button
                            onClick={() => statusMutation.mutate({ courseId: c.id, status: 'ARCHIVED' })}
                            disabled={statusMutation.isPending}
                            className="btn btn-sm btn-secondary gap-1"
                          >
                            <Archive size={12} /> Archive
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="flex items-center justify-between px-4 py-3 border-t border-admin-border">
            <p className="text-xs text-gray-500">Page {page + 1} of {totalPages}</p>
            <div className="flex gap-2">
              <button onClick={() => setPage(p => Math.max(0, p - 1))} disabled={page === 0} className="btn btn-secondary btn-sm disabled:opacity-40">
                <ChevronLeft size={14} />
              </button>
              <button onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))} disabled={page >= totalPages - 1} className="btn btn-secondary btn-sm disabled:opacity-40">
                <ChevronRight size={14} />
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
