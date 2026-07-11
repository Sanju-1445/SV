import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import api from '../lib/api'
import { UserX, Search, ChevronLeft, ChevronRight } from 'lucide-react'
import toast from 'react-hot-toast'

export default function UsersPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['admin-users', page],
    queryFn: () => api.get('/api/v1/admin/users', { params: { page, size: 20 } }),
    placeholderData: (prev) => prev,
  })

  const suspendMutation = useMutation({
    mutationFn: (userId: string) => api.post(`/api/v1/admin/users/${userId}/suspend`),
    onSuccess: () => {
      toast.success('User suspended')
      qc.invalidateQueries({ queryKey: ['admin-users'] })
    },
    onError: () => toast.error('Failed to suspend user'),
  })

  const users = data?.data?.content ?? data?.data?.users ?? []
  const totalPages = data?.data?.totalPages ?? 1

  const ROLE_BADGE: Record<string, string> = {
    STUDENT: 'badge-blue',
    INSTRUCTOR: 'badge-yellow',
    ADMIN: 'badge-green',
    SUPER_ADMIN: 'badge',
  }

  return (
    <div className="p-8 animate-fade-in">
      <div className="flex items-center justify-between mb-8">
        <div>
          <h1 className="text-2xl font-bold text-white">Users</h1>
          <p className="text-gray-500 text-sm mt-1">Manage platform users and roles</p>
        </div>
      </div>

      {/* Search */}
      <div className="relative mb-6 max-w-sm">
        <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-600" />
        <input
          id="user-search"
          type="text"
          placeholder="Search users…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="input pl-8 text-sm"
        />
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="border-b border-admin-border bg-admin-surface/50">
              <tr>
                <th className="th">Email</th>
                <th className="th">Role</th>
                <th className="th">Status</th>
                <th className="th">Joined</th>
                <th className="th">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                Array.from({ length: 8 }).map((_, i) => (
                  <tr key={i} className="border-b border-admin-border">
                    {Array.from({ length: 5 }).map((_, j) => (
                      <td key={j} className="td">
                        <div className="h-4 skeleton rounded w-24" />
                      </td>
                    ))}
                  </tr>
                ))
              ) : users.length === 0 ? (
                <tr>
                  <td colSpan={5} className="td text-center py-12 text-gray-600">
                    No users found
                  </td>
                </tr>
              ) : (
                users.map((u: any) => (
                  <tr key={u.userId ?? u.id} className="table-row">
                    <td className="td font-medium text-gray-200">{u.email}</td>
                    <td className="td">
                      <span className={ROLE_BADGE[u.role] ?? 'badge-gray'}>{u.role}</span>
                    </td>
                    <td className="td">
                      <span className={u.status === 'ACTIVE' ? 'badge-green' : 'badge-red'}>
                        {u.status}
                      </span>
                    </td>
                    <td className="td text-gray-500">{u.createdAt ? new Date(u.createdAt).toLocaleDateString() : '—'}</td>
                    <td className="td">
                      <button
                        onClick={() => suspendMutation.mutate(u.userId ?? u.id)}
                        disabled={suspendMutation.isPending || u.status === 'SUSPENDED'}
                        className="btn btn-sm btn-danger gap-1 disabled:opacity-40"
                        title="Suspend user"
                      >
                        <UserX size={12} /> Suspend
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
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
