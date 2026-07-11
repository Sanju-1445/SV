import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { courseApi } from '../services/api'
import CourseCard from '../components/CourseCard'
import LoadingSpinner from '../components/LoadingSpinner'
import { Search, SlidersHorizontal, X } from 'lucide-react'
import type { Category } from '../types'

export default function CoursesPage() {
  const [search, setSearch] = useState('')
  const [selectedCategory, setSelectedCategory] = useState<string | undefined>()
  const [page, setPage] = useState(0)

  const { data: categoriesData } = useQuery({
    queryKey: ['categories'],
    queryFn: () => courseApi.getCategories(),
    staleTime: 1000 * 60 * 10,
  })

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['courses', search, selectedCategory, page],
    queryFn: () => courseApi.browse({ search: search || undefined, categoryId: selectedCategory, page, size: 12 }),
    placeholderData: (prev) => prev,
  })

  const courses = data?.data?.content ?? []
  const totalPages = data?.data?.totalPages ?? 0
  const categories: Category[] = categoriesData?.data ?? []

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    setPage(0)
  }

  const clearFilters = () => {
    setSearch('')
    setSelectedCategory(undefined)
    setPage(0)
  }

  const hasFilters = search || selectedCategory

  return (
    <div className="container-xl mx-auto section animate-fade-in">
      {/* Header */}
      <div className="mb-10">
        <h1 className="text-4xl font-bold text-white mb-2">Explore Courses</h1>
        <p className="text-gray-500">Discover expert-led courses to grow your skills</p>
      </div>

      {/* Search + Filters */}
      <div className="flex flex-col sm:flex-row gap-4 mb-8">
        <form onSubmit={handleSearch} className="flex-1 relative">
          <Search size={16} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-500 pointer-events-none" />
          <input
            id="course-search"
            type="text"
            placeholder="Search courses…"
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0) }}
            className="input pl-10"
          />
        </form>

        <div className="flex items-center gap-2">
          <SlidersHorizontal size={16} className="text-gray-500" />
          <select
            id="category-filter"
            value={selectedCategory ?? ''}
            onChange={(e) => { setSelectedCategory(e.target.value || undefined); setPage(0) }}
            className="input min-w-[160px]"
          >
            <option value="">All Categories</option>
            {categories
              .filter(c => !c.parentId)
              .map(cat => (
                <option key={cat.id} value={cat.id}>{cat.name}</option>
              ))}
          </select>

          {hasFilters && (
            <button onClick={clearFilters} className="btn btn-ghost btn-sm gap-1">
              <X size={14} /> Clear
            </button>
          )}
        </div>
      </div>

      {/* Results */}
      {isLoading ? (
        <LoadingSpinner />
      ) : courses.length === 0 ? (
        <div className="text-center py-24 animate-fade-in">
          <div className="w-20 h-20 rounded-2xl bg-surface-card border border-surface-border flex items-center justify-center mx-auto mb-5">
            <Search size={32} className="text-gray-600" />
          </div>
          <h3 className="text-lg font-semibold text-white mb-2">No courses found</h3>
          <p className="text-gray-500 text-sm mb-5">Try adjusting your search or filters</p>
          {hasFilters && (
            <button onClick={clearFilters} className="btn btn-secondary">Clear filters</button>
          )}
        </div>
      ) : (
        <>
          <div className={`grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5 transition-opacity ${isFetching ? 'opacity-70' : 'opacity-100'}`}>
            {courses.map((course) => (
              <CourseCard key={course.id} course={course} />
            ))}
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-center gap-2 mt-12">
              <button
                onClick={() => setPage(p => Math.max(0, p - 1))}
                disabled={page === 0}
                className="btn btn-secondary btn-sm disabled:opacity-40"
              >
                Previous
              </button>
              <div className="flex gap-1">
                {Array.from({ length: Math.min(totalPages, 7) }).map((_, i) => (
                  <button
                    key={i}
                    onClick={() => setPage(i)}
                    className={`w-9 h-9 rounded-lg text-sm font-medium transition-all ${
                      i === page ? 'bg-brand-600 text-white' : 'text-gray-400 hover:bg-surface-hover'
                    }`}
                  >
                    {i + 1}
                  </button>
                ))}
              </div>
              <button
                onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
                disabled={page >= totalPages - 1}
                className="btn btn-secondary btn-sm disabled:opacity-40"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
