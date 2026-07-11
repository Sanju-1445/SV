import { useQuery } from '@tanstack/react-query'
import api from '../lib/api'
import { Users, BookOpen, ShieldCheck, TrendingUp, Activity, Clock } from 'lucide-react'

function StatCard({ label, value, icon: Icon, change, color }: {
  label: string; value: string | number; icon: any; change?: string; color: string
}) {
  return (
    <div className="stat-card animate-fade-in">
      <div className="flex items-center justify-between">
        <p className="text-xs font-medium text-gray-500 uppercase tracking-wider">{label}</p>
        <div className={`w-8 h-8 rounded-lg ${color} flex items-center justify-center`}>
          <Icon size={15} className="text-white" />
        </div>
      </div>
      <p className="text-2xl font-bold text-white">{value}</p>
      {change && <p className="text-xs text-green-400">{change}</p>}
    </div>
  )
}

export default function DashboardPage() {
  const { data: statsData, isLoading } = useQuery({
    queryKey: ['admin-stats'],
    queryFn: () => api.get('/api/v1/admin/stats'),
    refetchInterval: 30000,
  })

  const stats = statsData?.data

  const STAT_CARDS = [
    { label: 'Total Users',   value: '—',  icon: Users,       color: 'bg-indigo-600', change: '' },
    { label: 'Total Courses', value: '—',  icon: BookOpen,    color: 'bg-purple-600', change: '' },
    { label: 'Audit Events',  value: stats?.totalAuditLogs ?? '—', icon: ShieldCheck, color: 'bg-blue-600', change: '' },
    { label: 'Avg Response',  value: '—',  icon: TrendingUp,  color: 'bg-green-600',  change: '' },
  ]

  return (
    <div className="p-8 animate-fade-in">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-white">Dashboard</h1>
        <p className="text-gray-500 text-sm mt-1">Platform overview and key metrics</p>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        {STAT_CARDS.map((s) => <StatCard key={s.label} {...s} />)}
      </div>

      {/* Activity feed */}
      <div className="grid lg:grid-cols-2 gap-6">
        <div className="card p-5">
          <div className="flex items-center gap-2 mb-5">
            <Activity size={16} className="text-indigo-400" />
            <h2 className="text-sm font-semibold text-white">Recent Activity</h2>
          </div>
          <div className="space-y-3">
            {isLoading ? (
              Array.from({ length: 4 }).map((_, i) => (
                <div key={i} className="h-10 skeleton rounded-lg" />
              ))
            ) : (
              <p className="text-xs text-gray-600 py-4 text-center">
                No recent activity. Activity feed coming in Phase 2.
              </p>
            )}
          </div>
        </div>

        <div className="card p-5">
          <div className="flex items-center gap-2 mb-5">
            <Clock size={16} className="text-indigo-400" />
            <h2 className="text-sm font-semibold text-white">System Status</h2>
          </div>
          <div className="space-y-3">
            {[
              { name: 'API Gateway',         status: 'healthy' },
              { name: 'Auth Service',        status: 'healthy' },
              { name: 'Course Service',      status: 'healthy' },
              { name: 'Enrollment Service',  status: 'healthy' },
              { name: 'Payment Service',     status: 'healthy' },
            ].map(({ name, status }) => (
              <div key={name} className="flex items-center justify-between py-1.5">
                <span className="text-sm text-gray-400">{name}</span>
                <span className={`badge ${status === 'healthy' ? 'badge-green' : 'badge-red'}`}>
                  {status}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
