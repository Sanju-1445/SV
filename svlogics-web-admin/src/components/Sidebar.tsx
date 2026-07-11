import { NavLink, useNavigate } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'
import api from '../lib/api'
import {
  LayoutDashboard, Users, BookOpen,
  LogOut, Zap, Settings, FileText
} from 'lucide-react'

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/users',     label: 'Users',     icon: Users },
  { to: '/courses',   label: 'Courses',   icon: BookOpen },
  { to: '/audit',     label: 'Audit Logs',icon: FileText },
  { to: '/settings',  label: 'Settings',  icon: Settings },
]

export default function Sidebar() {
  const { user, logout } = useAuthStore()
  const navigate = useNavigate()

  const handleLogout = async () => {
    try { await api.post('/api/v1/auth/logout') } catch {}
    logout()
    navigate('/login')
  }

  return (
    <aside className="w-60 shrink-0 h-screen sticky top-0 flex flex-col border-r border-admin-border bg-admin-surface">
      {/* Logo */}
      <div className="flex items-center gap-2.5 px-5 h-16 border-b border-admin-border">
        <div className="w-7 h-7 rounded-lg bg-indigo-600 flex items-center justify-center">
          <Zap size={14} className="text-white" />
        </div>
        <div>
          <p className="text-sm font-bold text-white leading-none">SV Logics</p>
          <p className="text-[10px] text-indigo-400 font-medium">Admin Console</p>
        </div>
      </div>

      {/* Nav */}
      <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
        {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) => isActive ? 'sidebar-link-active' : 'sidebar-link'}
          >
            <Icon size={16} />
            {label}
          </NavLink>
        ))}
      </nav>

      {/* User footer */}
      <div className="p-3 border-t border-admin-border">
        <div className="flex items-center gap-3 px-3 py-2 rounded-lg mb-1">
          <div className="w-7 h-7 rounded-full bg-indigo-700 flex items-center justify-center text-white text-xs font-bold shrink-0">
            {user?.email?.[0]?.toUpperCase() ?? 'A'}
          </div>
          <div className="overflow-hidden">
            <p className="text-xs font-medium text-gray-200 truncate">{user?.email ?? 'admin'}</p>
            <p className="text-[10px] text-indigo-400">{user?.role ?? 'ADMIN'}</p>
          </div>
        </div>
        <button
          onClick={handleLogout}
          className="sidebar-link w-full text-red-400 hover:text-red-300 hover:bg-red-900/20"
        >
          <LogOut size={15} /> Sign out
        </button>
      </div>
    </aside>
  )
}
