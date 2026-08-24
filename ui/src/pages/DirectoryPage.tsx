import React, { useState, useEffect } from 'react'
import { employeeApi, analyticsApi } from '../api'
import { useEmployees } from '../hooks/useEmployees'
import { useToast } from '../context/ToastContext'
import { useCurrency } from '../context/CurrencyContext'
import FilterToolbar from '../components/employees/FilterToolbar'
import EmployeeTable from '../components/employees/EmployeeTable'
import EditEmployeeModal from '../components/employees/EditEmployeeModal'
import CreateEmployeeModal from '../components/employees/CreateEmployeeModal'
import ConfirmDialog from '../components/common/ConfirmDialog'
import type {
  Employee,
  EmployeeMetadata,
  CompensationSummaryResponse,
  CreateEmployeeRequest,
  UpdateEmployeeRequest,
} from '../types'
import { Users, DollarSign, RefreshCw, UserPlus, Sparkles, AlertCircle } from 'lucide-react'

export const DirectoryPage: React.FC = () => {
  const { showSuccess, showError } = useToast()
  const { targetCurrency } = useCurrency()

  const [metadata, setMetadata] = useState<EmployeeMetadata | null>(null)
  const [summary, setSummary] = useState<CompensationSummaryResponse | null>(null)
  const [loadingSummary, setLoadingSummary] = useState<boolean>(true)

  // Modals state
  const [selectedEmployee, setSelectedEmployee] = useState<Employee | null>(null)
  const [isEditModalOpen, setIsEditModalOpen] = useState<boolean>(false)
  const [isCreateModalOpen, setIsCreateModalOpen] = useState<boolean>(false)

  // Deactivation state
  const [deactivatingEmployee, setDeactivatingEmployee] = useState<Employee | null>(null)
  const [deactivating, setDeactivating] = useState<boolean>(false)

  // Directory state
  const {
    employees,
    pageInfo,
    loading: loadingEmployees,
    error: employeeError,
    filterParams,
    setFilter,
    resetFilters,
    setPage,
    setPageSize,
    createEmployee,
    updateEmployee,
    deactivateEmployee,
    refresh: refreshEmployees,
  } = useEmployees()

  const fetchOverviewMetrics = async () => {
    try {
      setLoadingSummary(true)
      const [metaRes, sumRes] = await Promise.all([
        employeeApi.getEmployeeMetadata(),
        analyticsApi.getCompensationSummary(targetCurrency),
      ])
      setMetadata(metaRes)
      setSummary(sumRes)
    } catch (err) {
      showError(err instanceof Error ? err.message : 'Failed to fetch compensation metrics')
    } finally {
      setLoadingSummary(false)
    }
  }

  useEffect(() => {
    fetchOverviewMetrics()
  }, [targetCurrency])

  const handleCreateEmployee = async (data: CreateEmployeeRequest) => {
    try {
      await createEmployee(data)
      showSuccess(`Successfully created employee ${data.firstName} ${data.lastName}`)
      fetchOverviewMetrics()
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to create employee'
      showError(msg)
      throw err
    }
  }

  const handleSaveEmployee = async (id: number, data: UpdateEmployeeRequest) => {
    try {
      await updateEmployee(id, data)
      showSuccess(`Employee record #${id} updated successfully`)
      fetchOverviewMetrics()
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to update employee'
      showError(msg)
      throw err
    }
  }

  const handleConfirmDirectDeactivate = async () => {
    if (!deactivatingEmployee) return
    try {
      setDeactivating(true)
      await deactivateEmployee(deactivatingEmployee.id)
      showSuccess(`Employee ${deactivatingEmployee.firstName} ${deactivatingEmployee.lastName} has been deactivated`)
      setDeactivatingEmployee(null)
      fetchOverviewMetrics()
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to deactivate employee'
      showError(msg)
    } finally {
      setDeactivating(false)
    }
  }

  const handleDeactivateFromModal = async (id: number) => {
    try {
      await deactivateEmployee(id)
      showSuccess(`Employee #${id} has been deactivated`)
      fetchOverviewMetrics()
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to deactivate employee'
      showError(msg)
      throw err
    }
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8">
      {/* Top Metric Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5 mb-8">
        <div className="p-5 bg-gradient-to-b from-gray-900 to-gray-900/60 border border-gray-800 rounded-2xl shadow-lg relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider text-gray-400">Active Headcount</span>
            <div className="p-2 bg-blue-500/10 text-blue-400 rounded-xl border border-blue-500/20">
              <Users className="w-4 h-4" />
            </div>
          </div>
          <div className="text-3xl font-extrabold text-white">
            {metadata ? metadata.activeHeadcount.toLocaleString() : '—'}
          </div>
          <div className="text-xs text-gray-500 mt-2 flex items-center gap-1.5">
            <span>Total registered:</span>
            <strong className="text-gray-300">{metadata ? metadata.totalHeadcount.toLocaleString() : '—'}</strong>
          </div>
        </div>

        <div className="p-5 bg-gradient-to-b from-gray-900 to-gray-900/60 border border-gray-800 rounded-2xl shadow-lg relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider text-gray-400">
              Total Payroll ({targetCurrency})
            </span>
            <div className="p-2 bg-emerald-500/10 text-emerald-400 rounded-xl border border-emerald-500/20">
              <DollarSign className="w-4 h-4" />
            </div>
          </div>
          <div className="text-3xl font-extrabold text-emerald-400 font-mono">
            {summary
              ? `${targetCurrency} ${summary.totalPayroll.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
              : '—'}
          </div>
          <div className="text-xs text-gray-500 mt-2">
            Mean Salary: <span className="text-gray-300 font-semibold">{summary ? `${targetCurrency} ${summary.metrics.mean.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}</span>
          </div>
        </div>

        <div className="p-5 bg-gradient-to-b from-gray-900 to-gray-900/60 border border-gray-800 rounded-2xl shadow-lg relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider text-gray-400">
              Median Salary ({targetCurrency})
            </span>
            <div className="p-2 bg-purple-500/10 text-purple-400 rounded-xl border border-purple-500/20">
              <Sparkles className="w-4 h-4" />
            </div>
          </div>
          <div className="text-3xl font-extrabold text-white font-mono">
            {summary
              ? `${targetCurrency} ${summary.metrics.median.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
              : '—'}
          </div>
          <div className="text-xs text-gray-500 mt-2">
            Std Dev: <span className="text-gray-300 font-semibold">{summary ? `${targetCurrency} ${summary.metrics.standardDeviation.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}</span>
          </div>
        </div>
      </div>

      {/* Directory Section Header & Actions */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-6">
        <div>
          <h1 className="text-2xl font-bold text-white tracking-tight">Employee Directory</h1>
          <p className="text-xs text-gray-400 mt-0.5">
            Real-time search, multi-field filtering, record edits, and soft-deactivation.
          </p>
        </div>

        <div className="flex items-center gap-3 w-full sm:w-auto">
          <button
            onClick={() => setIsCreateModalOpen(true)}
            className="flex-1 sm:flex-none flex items-center justify-center gap-2 px-4 py-2.5 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold rounded-xl shadow-lg shadow-indigo-950/50 transition-colors"
          >
            <UserPlus className="w-4 h-4" />
            Add Employee
          </button>

          <button
            onClick={() => {
              refreshEmployees()
              fetchOverviewMetrics()
            }}
            disabled={loadingEmployees || loadingSummary}
            className="flex items-center justify-center gap-2 px-4 py-2.5 bg-gray-800 hover:bg-gray-700 border border-gray-700 text-gray-200 hover:text-white text-xs font-semibold rounded-xl transition-colors disabled:opacity-50"
            title="Refresh directory data"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loadingEmployees ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>
      </div>

      {employeeError && (
        <div className="mb-6 p-4 bg-red-950/40 border border-red-500/40 rounded-2xl text-red-300 text-sm flex items-center gap-3">
          <AlertCircle className="w-5 h-5 flex-shrink-0 text-red-400" />
          <span>{employeeError}</span>
        </div>
      )}

      {/* Filter Toolbar */}
      <FilterToolbar
        filterParams={filterParams}
        onFilterChange={setFilter}
        onReset={resetFilters}
        availableDepartments={metadata?.departments}
        availableCountries={metadata?.countries}
      />

      {/* Employee Table */}
      <EmployeeTable
        employees={employees}
        loading={loadingEmployees}
        pageInfo={pageInfo}
        onPageChange={setPage}
        onPageSizeChange={setPageSize}
        onEditEmployee={(emp) => {
          setSelectedEmployee(emp)
          setIsEditModalOpen(true)
        }}
        onDeactivateEmployee={(emp) => setDeactivatingEmployee(emp)}
      />

      {/* Edit Employee Modal */}
      <EditEmployeeModal
        employee={selectedEmployee}
        isOpen={isEditModalOpen}
        onClose={() => {
          setIsEditModalOpen(false)
          setSelectedEmployee(null)
        }}
        onSave={handleSaveEmployee}
        onDeactivate={handleDeactivateFromModal}
      />

      {/* Create Employee Modal */}
      <CreateEmployeeModal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        onCreate={handleCreateEmployee}
      />

      {/* Direct Deactivation Dialog */}
      <ConfirmDialog
        isOpen={deactivatingEmployee !== null}
        title="Confirm Soft-Deactivation"
        message={`Are you sure you want to deactivate ${deactivatingEmployee?.firstName} ${deactivatingEmployee?.lastName}? Their active status will be set to false and excluded from live compensation calculations.`}
        confirmText="Yes, Deactivate"
        isDestructive={true}
        loading={deactivating}
        onConfirm={handleConfirmDirectDeactivate}
        onCancel={() => setDeactivatingEmployee(null)}
      />
    </div>
  )
}

export default DirectoryPage
