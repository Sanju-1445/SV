import { useQuery } from '@tanstack/react-query'
import api from '../lib/api'
import { FileText, ChevronLeft, ChevronRight } from 'lucide-react'
import { useState } from 'react'

export default function AuditPage() {
  const [page, setPage] = useState(0)

  const { data, isLoading } = useQuery({
    queryKey: ['audit-logs', page],
    queryFn: () => api.get('/api/v1/admin/audit-logs', { params: { page, size: 30, sort: 'timestamp,desc' } }),
    placeholderData: (prev) => prev,
  })

  const logs = data?.data?.content ?? []
  const totalPages = data?.data?.totalPages ?? 1

  const ACTION_COLOR: Record<string, string> = {
    SUSPEND_USER: 'badge-red',
    UPDATE_COURSE_STATUS: 'badge-yellow',
    CREATE_ADMIN: 'badge-blue',
  }

  return (
    <div className="p-8 animate-fade-in">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-white">Audit Logs</h1>
        <p className="text-gray-500 text-sm mt-1">Complete trail of all admin actions</p>
      </div>

      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="border-b border-admin-border bg-admin-surface/50">
              <tr>
                <th className="th">Timestamp</th>
                <th className="th">Admin</th>
                <th className="th">Action</th>
                <th className="th">Target</th>
                <th className="th">Details</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                Array.from({ length: 10 }).map((_, i) => (
                  <tr key={i} className="border-b border-admin-border">
                    {Array.from({ length: 5 }).map((_, j) => (
                      <td key={j} className="td"><div className="h-4 skeleton rounded w-20" /></td>
                    ))}
                  </tr>
                ))
              ) : logs.length === 0 ? (
                <tr>
                  <td colSpan={5} className="td text-center py-16">
                    <FileText size={32} className="mx-auto text-gray-700 mb-3" />
                    <p className="text-gray-600">No audit logs yet</p>
                  </td>
                </tr>
              ) : (
                logs.map((log: any) => (
                  <tr key={log.id} className="table-row">
                    <td className="td text-gray-500 text-xs">
                      {new Date(log.timestamp).toLocaleString()}
                    </td>
                    <td className="td font-mono text-xs text-gray-400">{log.adminId?.slice(0, 8)}…</td>
                    <td className="td">
                      <span className={ACTION_COLOR[log.action] ?? 'badge-gray'}>{log.action}</span>
                    </td>
                    <td className="td text-xs text-gray-500">{log.targetType}: {log.targetId?.slice(0, 8)}</td>
                    <td className="td text-xs text-gray-500 max-w-xs truncate">{log.details}</td>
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
