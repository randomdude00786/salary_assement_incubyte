import { useState, useEffect } from 'react'
import Header from './components/Header'
import { employeeApi, analyticsApi } from './api'
import type { EmployeeMetadata, CompensationSummaryResponse } from './types'
import { Users, DollarSign, AlertTriangle, RefreshCw } from 'lucide-react'

export function App() {
  const [metadata, setMetadata] = useState<EmployeeMetadata | null>(null)
  const [summary, setSummary] = useState<CompensationSummaryResponse | null>(null)
  const [loading, setLoading] = useState<boolean>(true)
  const [error, setError] = useState<string | null>(null)

  const fetchData = async () => {
    try {
      setLoading(true)
      setError(null)
      const [metaRes, sumRes] = await Promise.all([
        employeeApi.getEmployeeMetadata(),
        analyticsApi.getCompensationSummary('USD'),
      ])
      setMetadata(metaRes)
      setSummary(sumRes)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to fetch data from backend')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchData()
  }, [])

  return (
    <div className="min-h-screen bg-gray-950 text-gray-100 flex flex-col font-sans">
      <Header />

      <main className="flex-1 max-w-7xl w-full mx-auto px-6 py-8">
        <div className="flex items-center justify-between mb-8">
          <div>
            <h2 className="text-2xl font-bold text-white">System Overview</h2>
            <p className="text-sm text-gray-400">Live metrics from Spring Boot backend</p>
          </div>
          <button
            onClick={fetchData}
            disabled={loading}
            className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>

        {error && (
          <div className="mb-6 p-4 bg-red-900/20 border border-red-500/30 rounded-xl text-red-300 text-sm flex items-center gap-3">
            <AlertTriangle className="w-5 h-5 flex-shrink-0 text-red-400" />
            <span>{error}</span>
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
          <div className="p-6 bg-gray-900/60 border border-gray-800 rounded-2xl">
            <div className="flex items-center justify-between mb-4">
              <span className="text-sm font-medium text-gray-400">Active Headcount</span>
              <div className="p-2 bg-blue-500/10 text-blue-400 rounded-lg">
                <Users className="w-5 h-5" />
              </div>
            </div>
            <div className="text-3xl font-bold text-white">
              {metadata ? metadata.activeHeadcount.toLocaleString() : '—'}
            </div>
            <div className="text-xs text-gray-500 mt-2">
              Total registered: {metadata ? metadata.totalHeadcount.toLocaleString() : '—'}
            </div>
          </div>

          <div className="p-6 bg-gray-900/60 border border-gray-800 rounded-2xl">
            <div className="flex items-center justify-between mb-4">
              <span className="text-sm font-medium text-gray-400">Total Annual Payroll (USD)</span>
              <div className="p-2 bg-emerald-500/10 text-emerald-400 rounded-lg">
                <DollarSign className="w-5 h-5" />
              </div>
            </div>
            <div className="text-3xl font-bold text-white">
              {summary ? `$${summary.totalPayroll.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}
            </div>
            <div className="text-xs text-gray-500 mt-2">
              Mean Salary: {summary ? `$${summary.metrics.mean.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}
            </div>
          </div>

          <div className="p-6 bg-gray-900/60 border border-gray-800 rounded-2xl">
            <div className="flex items-center justify-between mb-4">
              <span className="text-sm font-medium text-gray-400">Median Salary (USD)</span>
              <div className="p-2 bg-purple-500/10 text-purple-400 rounded-lg">
                <DollarSign className="w-5 h-5" />
              </div>
            </div>
            <div className="text-3xl font-bold text-white">
              {summary ? `$${summary.metrics.median.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}
            </div>
            <div className="text-xs text-gray-500 mt-2">
              Std Dev: {summary ? `$${summary.metrics.standardDeviation.toLocaleString(undefined, { minimumFractionDigits: 2 })}` : '—'}
            </div>
          </div>
        </div>
      </main>
    </div>
  )
}

export default App
