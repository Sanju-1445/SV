import { Link } from 'react-router-dom'
import { Zap, MessageCircle, ExternalLink, Code2, Play } from 'lucide-react'

export default function Footer() {
  return (
    <footer className="border-t border-surface-border bg-surface-card mt-auto">
      <div className="container-xl section py-12">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-8">
          <div className="col-span-2 md:col-span-1">
            <Link to="/" className="flex items-center gap-2 mb-4">
              <div className="w-7 h-7 rounded-lg bg-gradient-brand flex items-center justify-center">
                <Zap size={14} className="text-white" />
              </div>
              <span className="font-bold text-white">SV <span className="text-brand-400">Logics</span></span>
            </Link>
            <p className="text-sm text-gray-500 leading-relaxed">
              Level up your skills with world-class instructors. Learn at your own pace.
            </p>
            <div className="flex gap-3 mt-5">
              {[MessageCircle, ExternalLink, Code2, Play].map((Icon, i) => (
                <button key={i} className="w-8 h-8 rounded-lg bg-surface-border hover:bg-brand-800 flex items-center justify-center text-gray-400 hover:text-white transition-all">
                  <Icon size={14} />
                </button>
              ))}
            </div>
          </div>

          <div>
            <h4 className="text-sm font-semibold text-white mb-4">Platform</h4>
            <ul className="space-y-2.5">
              {['Explore Courses', 'Become an Instructor', 'Enterprise', 'Blog'].map(item => (
                <li key={item}><a href="#" className="text-sm text-gray-500 hover:text-white transition-colors">{item}</a></li>
              ))}
            </ul>
          </div>

          <div>
            <h4 className="text-sm font-semibold text-white mb-4">Support</h4>
            <ul className="space-y-2.5">
              {['Help Center', 'Privacy Policy', 'Terms of Service', 'Contact Us'].map(item => (
                <li key={item}><a href="#" className="text-sm text-gray-500 hover:text-white transition-colors">{item}</a></li>
              ))}
            </ul>
          </div>

          <div>
            <h4 className="text-sm font-semibold text-white mb-4">Categories</h4>
            <ul className="space-y-2.5">
              {['Development', 'Business', 'Design', 'Marketing'].map(item => (
                <li key={item}><a href="#" className="text-sm text-gray-500 hover:text-white transition-colors">{item}</a></li>
              ))}
            </ul>
          </div>
        </div>

        <div className="divider mt-10 pt-6 flex flex-col sm:flex-row items-center justify-between gap-3">
          <p className="text-xs text-gray-600">© {new Date().getFullYear()} SV Logics. All rights reserved.</p>
          <div className="flex gap-1">
            <span className="badge-brand text-xs">Phase 1 MVP</span>
          </div>
        </div>
      </div>
    </footer>
  )
}
