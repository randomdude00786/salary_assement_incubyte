import React from 'react'
import { Edit2, ShieldAlert, ChevronLeft, ChevronRight, UserX, CheckCircle2, XCircle } from 'lucide-react'
import type { Employee } from '../../types'

export interface EmployeeTableProps {
  employees: Employee[]
  loading: boolean
  pageInfo: {
    pageNumber: number
    pageSize: number
    totalElements: number
    totalPages: number
    first: boolean
    last: boolean
    hasNext: boolean
    hasPrevious: boolean
  }
  onPageChange: (page: number) => void
  onPageSizeChange: (pageSize: number) => void
  onEditEmployee: (employee: Employee) => void
  onDeactivateEmployee: (employee: Employee) => void
}

export const EmployeeTable: React.FC<EmployeeTableProps> = ({
  employees,
  loading,
  pageInfo,
  onPageChange,
  onPageSizeChange,
  onEditEmployee,
  onDeactivateEmployee,
}) => {
  const formatCurrency = (amount: number, currency: string) => {
    try {
      return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency,
        maximumFractionDigits: 2,
      }).format(amount)
    } catch {
      return `${currency} ${amount.toLocaleString(undefined, { minimumFractionDigits: 2 })}`
    }
  }

  return (
    <div className="bg-gray-900/70 border border-gray-800 rounded-2xl overflow-hidden shadow-2xl backdrop-blur-sm">
      {/* Table Content */}
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse text-sm">
          <thead>
            <tr className="border-b border-gray-800 bg-gray-950/60 text-xs font-semibold text-gray-400 uppercase tracking-wider">
              <th className="py-4 px-5">Employee</th>
              <th className="py-4 px-5">Department & Role</th>
              <th className="py-4 px-5 text-center">Country</th>
              <th className="py-4 px-5 text-right">Base Salary</th>
              <th className="py-4 px-5 text-right">Normalized (USD)</th>
              <th className="py-4 px-5 text-center">Status</th>
              <th className="py-4 px-5 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-800/60">
            {loading ? (
              <tr>
                <td colSpan={7} className="py-16 text-center text-gray-400">
                  <div className="flex flex-col items-center justify-center gap-3">
                    <div className="w-8 h-8 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin" />
                    <span>Loading employee records...</span>
                  </div>
                </td>
              </tr>
            ) : employees.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-16 text-center text-gray-400">
                  <div className="flex flex-col items-center justify-center gap-3">
                    <UserX className="w-10 h-10 text-gray-600" />
                    <p className="text-base font-semibold text-gray-300">No employees found</p>
                    <p className="text-xs text-gray-500">Try adjusting your filters or search keywords.</p>
                  </div>
                </td>
              </tr>
            ) : (
              employees.map((emp) => (
                <tr
                  key={emp.id}
                  onClick={() => onEditEmployee(emp)}
                  className="hover:bg-gray-800/40 transition-colors cursor-pointer group"
                  data-testid={`employee-row-${emp.id}`}
                >
                  {/* Name & Email */}
                  <td className="py-4 px-5">
                    <div className="font-semibold text-white group-hover:text-indigo-400 transition-colors">
                      {emp.firstName} {emp.lastName}
                    </div>
                    <div className="text-xs text-gray-400 font-mono">{emp.email}</div>
                  </td>

                  {/* Department & Role */}
                  <td className="py-4 px-5">
                    <div className="text-gray-200 font-medium">{emp.department}</div>
                    <div className="text-xs text-gray-400">{emp.role}</div>
                  </td>

                  {/* Country */}
                  <td className="py-4 px-5 text-center">
                    <span className="px-2.5 py-1 bg-gray-800 border border-gray-700/60 rounded-lg text-xs font-mono font-medium text-gray-300">
                      {emp.country}
                    </span>
                  </td>

                  {/* Base Salary */}
                  <td className="py-4 px-5 text-right font-mono font-medium text-gray-200">
                    {formatCurrency(emp.salary, emp.currency)}
                  </td>

                  {/* Normalized USD Salary */}
                  <td className="py-4 px-5 text-right font-mono font-semibold text-emerald-400">
                    {formatCurrency(emp.normalizedSalaryUSD, 'USD')}
                  </td>

                  {/* Status */}
                  <td className="py-4 px-5 text-center">
                    {emp.active ? (
                      <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/30">
                        <CheckCircle2 className="w-3 h-3" />
                        Active
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-rose-500/10 text-rose-400 border border-rose-500/30">
                        <XCircle className="w-3 h-3" />
                        Inactive
                      </span>
                    )}
                  </td>

                  {/* Actions */}
                  <td className="py-4 px-5 text-right" onClick={(e) => e.stopPropagation()}>
                    <div className="flex items-center justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => onEditEmployee(emp)}
                        className="p-1.5 text-gray-400 hover:text-indigo-400 hover:bg-gray-800 rounded-lg transition-colors"
                        title="Edit employee"
                        aria-label={`Edit ${emp.firstName} ${emp.lastName}`}
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>

                      {emp.active && (
                        <button
                          type="button"
                          onClick={() => onDeactivateEmployee(emp)}
                          className="p-1.5 text-gray-400 hover:text-red-400 hover:bg-gray-800 rounded-lg transition-colors"
                          title="Deactivate employee"
                          aria-label={`Deactivate ${emp.firstName} ${emp.lastName}`}
                        >
                          <ShieldAlert className="w-4 h-4" />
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

      {/* Pagination Footer */}
      <div className="px-6 py-4 bg-gray-950/80 border-t border-gray-800 flex flex-col sm:flex-row items-center justify-between gap-4">
        {/* Total & Page Size */}
        <div className="flex items-center gap-4 text-xs text-gray-400">
          <span>
            Showing <strong className="text-white">{employees.length > 0 ? pageInfo.pageNumber * pageInfo.pageSize + 1 : 0}</strong> to{' '}
            <strong className="text-white">
              {Math.min((pageInfo.pageNumber + 1) * pageInfo.pageSize, pageInfo.totalElements)}
            </strong>{' '}
            of <strong className="text-white">{pageInfo.totalElements.toLocaleString()}</strong> results
          </span>

          <div className="flex items-center gap-1.5">
            <span>Rows:</span>
            <select
              value={pageInfo.pageSize}
              onChange={(e) => onPageSizeChange(Number(e.target.value))}
              className="bg-gray-900 border border-gray-800 rounded-lg px-2 py-1 text-xs text-white focus:outline-none focus:border-indigo-500"
              aria-label="Rows per page"
            >
              <option value="10">10</option>
              <option value="25">25</option>
              <option value="50">50</option>
              <option value="100">100</option>
            </select>
          </div>
        </div>

        {/* Page Nav */}
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => onPageChange(pageInfo.pageNumber - 1)}
            disabled={pageInfo.first || loading}
            className="flex items-center gap-1 px-3 py-1.5 rounded-lg border border-gray-800 text-xs font-medium text-gray-300 hover:bg-gray-800 hover:text-white disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
            aria-label="Previous page"
          >
            <ChevronLeft className="w-4 h-4" />
            Previous
          </button>

          <span className="text-xs text-gray-400 px-2 font-mono">
            Page {pageInfo.totalPages === 0 ? 0 : pageInfo.pageNumber + 1} of {pageInfo.totalPages}
          </span>

          <button
            type="button"
            onClick={() => onPageChange(pageInfo.pageNumber + 1)}
            disabled={pageInfo.last || loading}
            className="flex items-center gap-1 px-3 py-1.5 rounded-lg border border-gray-800 text-xs font-medium text-gray-300 hover:bg-gray-800 hover:text-white disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
            aria-label="Next page"
          >
            Next
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  )
}

export default EmployeeTable
