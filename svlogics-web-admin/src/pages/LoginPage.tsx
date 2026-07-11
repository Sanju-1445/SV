import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMutation } from '@tanstack/react-query'
import api from '../lib/api'
import { useAuthStore } from '../store/authStore'
import { useNavigate } from 'react-router-dom'
import { ShieldCheck, Eye, EyeOff } from 'lucide-react'
import { useState } from 'react'
import toast from 'react-hot-toast'

const schema = z.object({
  email: z.string().email('Enter a valid email'),
  password: z.string().min(6, 'At least 6 characters'),
})
type FormData = z.infer<typeof schema>

export default function LoginPage() {
  const { setUser } = useAuthStore()
  const navigate = useNavigate()
  const [showPwd, setShowPwd] = useState(false)

  const mutation = useMutation({
    mutationFn: (data: FormData) => api.post('/api/v1/auth/login', data),
    onSuccess: (res) => {
      const user = res.data
      if (!['ADMIN', 'SUPER_ADMIN'].includes(user.role)) {
        toast.error('Access denied. Admin accounts only.')
        return
      }
      setUser(user)
      toast.success('Welcome back!')
      navigate('/dashboard')
    },
    onError: (err: any) => {
      toast.error(err?.response?.data?.detail ?? 'Invalid credentials')
    },
  })

  const { register, handleSubmit, formState: { errors } } = useForm<FormData>({ resolver: zodResolver(schema) })

  return (
    <div className="min-h-screen flex items-center justify-center bg-admin-bg px-4">
      <div className="w-full max-w-sm animate-slide-up">
        <div className="text-center mb-8">
          <div className="w-14 h-14 rounded-2xl bg-indigo-600 flex items-center justify-center mx-auto mb-4 shadow-lg">
            <ShieldCheck size={28} className="text-white" />
          </div>
          <h1 className="text-2xl font-bold text-white">Admin Console</h1>
          <p className="text-gray-500 text-sm mt-1">SV Logics — Staff access only</p>
        </div>

        <div className="card p-6">
          <form id="admin-login-form" onSubmit={handleSubmit((d) => mutation.mutate(d))} className="space-y-4">
            <div>
              <label htmlFor="admin-email" className="label">Email</label>
              <input id="admin-email" type="email" {...register('email')} placeholder="admin@svlogics.com" className="input" />
              {errors.email && <p className="text-xs text-red-400 mt-1">{errors.email.message}</p>}
            </div>
            <div>
              <label htmlFor="admin-password" className="label">Password</label>
              <div className="relative">
                <input id="admin-password" type={showPwd ? 'text' : 'password'} {...register('password')} placeholder="••••••••" className="input pr-9" />
                <button type="button" onClick={() => setShowPwd(v => !v)} className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-500 hover:text-gray-300">
                  {showPwd ? <EyeOff size={14} /> : <Eye size={14} />}
                </button>
              </div>
              {errors.password && <p className="text-xs text-red-400 mt-1">{errors.password.message}</p>}
            </div>
            <button type="submit" disabled={mutation.isPending} className="btn btn-primary w-full mt-2">
              {mutation.isPending
                ? <><div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" /> Signing in…</>
                : 'Sign in to Admin'}
            </button>
          </form>
        </div>

        <p className="text-center text-xs text-gray-700 mt-5">
          This portal is restricted to SV Logics staff only.
        </p>
      </div>
    </div>
  )
}
