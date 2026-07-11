import { Link, useNavigate } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'
import { authApi } from '../services/api'
import { BookOpen, LayoutDashboard, LogOut, Menu, X, ChevronDown, Zap } from 'lucide-react'
import { useState } from 'react'

export default function Navbar() {
  const { user, logout } = useAuthStore()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)

  const handleLogout = async () => {
    try { await authApi.logout() } catch {}
    logout()
    navigate('/')
  }

  return (
    <nav className="sticky top-0 z-50 border-b border-surface-border bg-surface/80 backdrop-blur-xl">
      <div className="container-xl flex items-center justify-between h-16 px-4 sm:px-6 lg:px-8">
        {/* Logo */}
        <Link to="/" className="flex items-center gap-2.5 group">
          <div className="w-8 h-8 rounded-lg bg-gradient-brand flex items-center justify-center shadow-glow">
            <Zap size={16} className="text-white" />
          </div>
          <span className="font-bold text-lg tracking-tight text-white">
            SV <span className="text-brand-400">Logics</span>
          </span>
        </Link>

        {/* Desktop Nav */}
        <div className="hidden md:flex items-center gap-6">
          <Link to="/courses" className="nav-link">Explore</Link>
          {user?.role === 'INSTRUCTOR' && (
            <Link to="/instructor/dashboard" className="nav-link">Teach</Link>
          )}
        </div>

        {/* Desktop Right */}
        <div className="hidden md:flex items-center gap-3">
          {user ? (
            <div className="relative">
              <button
                onClick={() => setProfileOpen(!profileOpen)}
                className="flex items-center gap-2 px-3 py-2 rounded-xl hover:bg-surface-hover transition-colors"
              >
                <div className="w-8 h-8 rounded-full bg-gradient-brand flex items-center justify-center text-white text-sm font-bold">
                  {user.email[0].toUpperCase()}
                </div>
                <ChevronDown size={14} className="text-gray-400" />
              </button>

              {profileOpen && (
                <div className="absolute right-0 top-12 w-52 card shadow-card-hover py-1 animate-slide-up z-50">
                  <div className="px-4 py-2 border-b border-surface-border">
                    <p className="text-sm font-medium text-white truncate">{user.email}</p>
                    <p className="text-xs text-brand-400 mt-0.5">{user.role}</p>
                  </div>
                  <Link
                    to="/dashboard"
                    onClick={() => setProfileOpen(false)}
                    className="flex items-center gap-2 px-4 py-2.5 text-sm text-gray-300 hover:bg-surface-hover hover:text-white transition-colors"
                  >
                    <LayoutDashboard size={14} /> My Learning
                  </Link>
                  <Link
                    to="/dashboard"
                    onClick={() => setProfileOpen(false)}
                    className="flex items-center gap-2 px-4 py-2.5 text-sm text-gray-300 hover:bg-surface-hover hover:text-white transition-colors"
                  >
                    <BookOpen size={14} /> My Courses
                  </Link>
                  <button
                    onClick={handleLogout}
                    className="w-full flex items-center gap-2 px-4 py-2.5 text-sm text-red-400 hover:bg-surface-hover transition-colors"
                  >
                    <LogOut size={14} /> Sign out
                  </button>
                </div>
              )}
            </div>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost btn-sm">Sign in</Link>
              <Link to="/signup" className="btn btn-primary btn-sm">Get started</Link>
            </>
          )}
        </div>

        {/* Mobile menu button */}
        <button
          className="md:hidden p-2 rounded-lg hover:bg-surface-hover"
          onClick={() => setMenuOpen(!menuOpen)}
        >
          {menuOpen ? <X size={20} /> : <Menu size={20} />}
        </button>
      </div>

      {/* Mobile menu */}
      {menuOpen && (
        <div className="md:hidden border-t border-surface-border bg-surface-card animate-slide-up">
          <div className="px-4 py-4 space-y-2">
            <Link to="/courses" className="block py-2 text-gray-300 hover:text-white" onClick={() => setMenuOpen(false)}>
              Explore Courses
            </Link>
            {!user ? (
              <div className="flex flex-col gap-2 pt-2">
                <Link to="/login" className="btn btn-secondary" onClick={() => setMenuOpen(false)}>Sign in</Link>
                <Link to="/signup" className="btn btn-primary" onClick={() => setMenuOpen(false)}>Get started</Link>
              </div>
            ) : (
              <button onClick={handleLogout} className="text-red-400 py-2 text-sm">Sign out</button>
            )}
          </div>
        </div>
      )}
    </nav>
  )
}
