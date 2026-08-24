import React, { useState, useEffect } from 'react'
import { Search, RotateCcw, Filter } from 'lucide-react'
import { useDebounce } from '../../hooks/useDebounce'
import type { EmployeeFilterParams } from '../../types'

export interface FilterToolbarProps {
  filterParams: EmployeeFilterParams
  onFilterChange: (params: Partial<EmployeeFilterParams>) => void
  onReset: () => void
  availableDepartments?: string[]
  availableCountries?: string[]
}

const DEFAULT_DEPARTMENTS = [
  'Engineering',
  'Product',
  'Design',
  'Sales',
  'Marketing',
  'Finance',
  'Human Resources',
  'Legal',
  'Operations',
  'Customer Support',
  'Executive Office',
]

const DEFAULT_COUNTRIES = [
  'USA',
  'GBR',
  'DEU',
  'FRA',
  'JPN',
  'CAN',
  'AUS',
  'IND',
  'CHE',
  'SGP',
]

export const FilterToolbar: React.FC<FilterToolbarProps> = ({
  filterParams,
  onFilterChange,
  onReset,
  availableDepartments = DEFAULT_DEPARTMENTS,
  availableCountries = DEFAULT_COUNTRIES,
}) => {
  const [searchTerm, setSearchTerm] = useState<string>(filterParams.name || '')
  const debouncedSearch = useDebounce<string>(searchTerm, 350)

  // Sync debounced search to parent filter change
  useEffect(() => {
    if (debouncedSearch !== (filterParams.name || '')) {
      onFilterChange({ name: debouncedSearch })
    }
  }, [debouncedSearch, filterParams.name, onFilterChange])

  // Sync local search term if parent filter is reset
  useEffect(() => {
    setSearchTerm(filterParams.name || '')
  }, [filterParams.name])

  return (
    <div className="bg-gray-900/80 border border-gray-800/80 rounded-2xl p-4 mb-6 shadow-xl backdrop-blur-sm">
      <div className="flex flex-col lg:flex-row items-stretch lg:items-center gap-4 justify-between">
        {/* Search input with debounce */}
        <div className="relative flex-1 min-w-[260px]">
          <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
          <input
            type="text"
            placeholder="Search by first or last name..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-10 pr-4 py-2.5 bg-gray-950/70 border border-gray-800 rounded-xl text-sm text-gray-100 placeholder-gray-500 focus:outline-none focus:border-indigo-500/80 focus:ring-2 focus:ring-indigo-500/20 transition-all"
            aria-label="Search employees by name"
          />
        </div>

        {/* Filter Dropdowns */}
        <div className="flex flex-wrap items-center gap-3">
          {/* Department filter */}
          <div className="relative min-w-[170px]">
            <select
              value={filterParams.department || ''}
              onChange={(e) => onFilterChange({ department: e.target.value || undefined })}
              className="w-full appearance-none pl-3 pr-8 py-2.5 bg-gray-950/70 border border-gray-800 rounded-xl text-sm text-gray-200 focus:outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 transition-all cursor-pointer"
              aria-label="Filter by department"
            >
              <option value="">All Departments</option>
              {availableDepartments.map((dept) => (
                <option key={dept} value={dept}>
                  {dept}
                </option>
              ))}
            </select>
            <Filter className="w-3.5 h-3.5 absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 pointer-events-none" />
          </div>

          {/* Country filter */}
          <div className="relative min-w-[140px]">
            <select
              value={filterParams.country || ''}
              onChange={(e) => onFilterChange({ country: e.target.value || undefined })}
              className="w-full appearance-none pl-3 pr-8 py-2.5 bg-gray-950/70 border border-gray-800 rounded-xl text-sm text-gray-200 focus:outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 transition-all cursor-pointer"
              aria-label="Filter by country"
            >
              <option value="">All Countries</option>
              {availableCountries.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
            <Filter className="w-3.5 h-3.5 absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 pointer-events-none" />
          </div>

          {/* Sort Column */}
          <div className="relative min-w-[140px]">
            <select
              value={filterParams.sortBy || 'id'}
              onChange={(e) => onFilterChange({ sortBy: e.target.value })}
              className="w-full appearance-none pl-3 pr-8 py-2.5 bg-gray-950/70 border border-gray-800 rounded-xl text-sm text-gray-200 focus:outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 transition-all cursor-pointer"
              aria-label="Sort by column"
            >
              <option value="id">Sort by ID</option>
              <option value="lastName">Sort by Name</option>
              <option value="salary">Sort by Salary</option>
              <option value="department">Sort by Department</option>
              <option value="country">Sort by Country</option>
            </select>
          </div>

          {/* Sort Direction Toggle */}
          <button
            type="button"
            onClick={() =>
              onFilterChange({
                sortDir: filterParams.sortDir === 'asc' ? 'desc' : 'asc',
              })
            }
            className="px-3 py-2.5 bg-gray-950/70 hover:bg-gray-800/80 border border-gray-800 rounded-xl text-xs font-semibold text-gray-300 transition-colors uppercase tracking-wider"
            title="Toggle sort order"
          >
            {filterParams.sortDir === 'desc' ? 'DESC ↓' : 'ASC ↑'}
          </button>

          {/* Reset Filters */}
          <button
            type="button"
            onClick={onReset}
            className="flex items-center gap-1.5 px-3 py-2.5 bg-gray-800 hover:bg-gray-700 text-gray-300 hover:text-white rounded-xl text-sm font-medium transition-colors"
            title="Reset all filters"
          >
            <RotateCcw className="w-4 h-4" />
            <span className="hidden sm:inline">Reset</span>
          </button>
        </div>
      </div>
    </div>
  )
}

export default FilterToolbar
