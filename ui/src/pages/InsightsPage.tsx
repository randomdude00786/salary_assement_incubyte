import React, { useState, useEffect, useCallback } from 'react'
import { analyticsApi } from '../api'
import { useCurrency } from '../context/CurrencyContext'
import { useToast } from '../context/ToastContext'
import type {
  CompensationSummaryResponse,
  OutlierReportResponse,
  OutlierMethod,
} from '../types'
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
  Legend,
} from 'recharts'
import {
  TrendingUp,
  AlertTriangle,
  RefreshCw,
  Sliders,
  PieChart as ChartIcon,
  ShieldCheck,
} from 'lucide-react'

export const InsightsPage: React.FC = () => {
  const { targetCurrency } = useCurrency()
  const { showError } = useToast()

  // Summary analytics state
  const [summary, setSummary] = useState<CompensationSummaryResponse | null>(null)
  const [loadingSummary, setLoadingSummary] = useState<boolean>(true)

  // Outlier detection state
  const [outlierMethod, setOutlierMethod] = useState<OutlierMethod>('IQR')
  const [threshold, setThreshold] = useState<number>(1.5)
  const [outlierReport, setOutlierReport] = useState<OutlierReportResponse | null>(null)
  const [loadingOutliers, setLoadingOutliers] = useState<boolean>(true)

  const fetchSummary = useCallback(async () => {
    try {
      setLoadingSummary(true)
      const res = await analyticsApi.getCompensationSummary(targetCurrency)
      setSummary(res)
    } catch (err) {
      showError(err instanceof Error ? err.message : 'Failed to fetch compensation summary')
    } finally {
      setLoadingSummary(false)
    }
  }, [targetCurrency, showError])

  const fetchOutliers = useCallback(async () => {
    try {
      setLoadingOutliers(true)
      const res = await analyticsApi.getOutliers(outlierMethod, threshold, targetCurrency)
      setOutlierReport(res)
    } catch (err) {
      showError(err instanceof Error ? err.message : 'Failed to fetch outlier report')
    } finally {
      setLoadingOutliers(false)
    }
  }, [outlierMethod, threshold, targetCurrency, showError])

  useEffect(() => {
    fetchSummary()
  }, [fetchSummary])

  useEffect(() => {
    fetchOutliers()
  }, [fetchOutliers])

  const handleMethodChange = (method: OutlierMethod) => {
    setOutlierMethod(method)
    setThreshold(method === 'IQR' ? 1.5 : 2.5)
  }

  const formatCurrency = (val: number) => {
    return `${targetCurrency} ${val.toLocaleString('en-US', {
      minimumFractionDigits: 0,
      maximumFractionDigits: 0,
    })}`
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-8">
        <div>
          <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2.5">
            <TrendingUp className="w-6 h-6 text-indigo-400" />
            Compensation Analytics & Anomaly Detection
          </h1>
          <p className="text-xs text-gray-400 mt-1">
            Global payroll distribution, statistical percentiles, and dynamic outlier screening.
          </p>
        </div>

        <button
          onClick={() => {
            fetchSummary()
            fetchOutliers()
          }}
          disabled={loadingSummary || loadingOutliers}
          className="flex items-center gap-2 px-4 py-2.5 bg-gray-800 hover:bg-gray-700 border border-gray-700 text-gray-200 hover:text-white text-xs font-semibold rounded-xl transition-colors disabled:opacity-50"
        >
          <RefreshCw
            className={`w-3.5 h-3.5 ${loadingSummary || loadingOutliers ? 'animate-spin' : ''}`}
          />
          Refresh Analytics
        </button>
      </div>

      {/* Statistical Summary & Percentiles Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8 gap-3 mb-8">
        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">Headcount</div>
          <div className="text-xl font-bold text-white mt-1">
            {summary ? summary.totalHeadcount.toLocaleString('en-US') : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl col-span-2">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">Total Annual Payroll</div>
          <div className="text-xl font-bold text-emerald-400 font-mono mt-1">
            {summary ? formatCurrency(summary.totalPayroll) : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">Mean Salary</div>
          <div className="text-lg font-bold text-white font-mono mt-1">
            {summary ? formatCurrency(summary.metrics.mean) : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">Median (P50)</div>
          <div className="text-lg font-bold text-indigo-400 font-mono mt-1">
            {summary ? formatCurrency(summary.metrics.median) : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">25th %ile (P25)</div>
          <div className="text-lg font-bold text-gray-200 font-mono mt-1">
            {summary ? formatCurrency(summary.metrics.p25) : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">75th %ile (P75)</div>
          <div className="text-lg font-bold text-gray-200 font-mono mt-1">
            {summary ? formatCurrency(summary.metrics.p75) : '—'}
          </div>
        </div>

        <div className="p-4 bg-gray-900/80 border border-gray-800 rounded-2xl">
          <div className="text-[11px] font-semibold text-gray-400 uppercase">90th %ile (P90)</div>
          <div className="text-lg font-bold text-purple-400 font-mono mt-1">
            {summary ? formatCurrency(summary.metrics.p90) : '—'}
          </div>
        </div>
      </div>

      {/* Department Breakdown Visualizations */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-10">
        {/* Recharts Bar Chart */}
        <div className="lg:col-span-2 bg-gray-900/70 border border-gray-800 rounded-2xl p-5 shadow-xl">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <ChartIcon className="w-4 h-4 text-indigo-400" />
              Department Salary & Headcount Distribution ({targetCurrency})
            </h2>
            <span className="text-xs text-gray-400 font-mono">Mean vs Median Comparison</span>
          </div>

          <div className="h-72 w-full">
            {loadingSummary ? (
              <div className="h-full flex items-center justify-center text-gray-400">
                <div className="w-6 h-6 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin mr-2" />
                Loading distribution chart...
              </div>
            ) : summary?.departmentBreakdown ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={summary.departmentBreakdown}
                  margin={{ top: 10, right: 10, left: 10, bottom: 25 }}
                >
                  <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" vertical={false} />
                  <XAxis
                    dataKey="department"
                    stroke="#9ca3af"
                    fontSize={11}
                    angle={-25}
                    textAnchor="end"
                  />
                  <YAxis
                    stroke="#9ca3af"
                    fontSize={11}
                    tickFormatter={(v) => `$${(v / 1000).toFixed(0)}k`}
                  />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#111827',
                      borderColor: '#374151',
                      borderRadius: '0.75rem',
                      color: '#f3f4f6',
                      fontSize: '12px',
                    }}
                    formatter={(value: any) => [`${targetCurrency} ${Number(value).toLocaleString()}`, '']}
                  />
                  <Legend wrapperStyle={{ fontSize: '11px', paddingTop: '10px' }} />
                  <Bar dataKey="medianSalary" name="Median Salary" fill="#6366f1" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="meanSalary" name="Mean Salary" fill="#10b981" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            ) : null}
          </div>
        </div>

        {/* Department Payroll Breakdown Table */}
        <div className="bg-gray-900/70 border border-gray-800 rounded-2xl p-5 shadow-xl overflow-hidden flex flex-col">
          <h2 className="text-base font-bold text-white mb-3">Department Breakdown</h2>
          <div className="flex-1 overflow-y-auto max-h-72 divide-y divide-gray-800/80 pr-1">
            {summary?.departmentBreakdown.map((dept) => (
              <div key={dept.department} className="py-2.5 flex items-center justify-between text-xs">
                <div>
                  <div className="font-semibold text-gray-200">{dept.department}</div>
                  <div className="text-gray-500">{dept.headcount} employees</div>
                </div>
                <div className="text-right font-mono">
                  <div className="text-indigo-400 font-semibold">{formatCurrency(dept.medianSalary)}</div>
                  <div className="text-[10px] text-gray-400">Total: {formatCurrency(dept.totalPayroll)}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Outlier & Anomaly Detection Inspector */}
      <div className="bg-gray-900/70 border border-gray-800 rounded-2xl p-6 shadow-xl backdrop-blur-sm">
        <div className="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-4 pb-6 border-b border-gray-800 mb-6">
          <div>
            <h2 className="text-xl font-bold text-white flex items-center gap-2.5">
              <AlertTriangle className="w-5 h-5 text-amber-400" />
              Compensation Anomaly & Outlier Inspector
            </h2>
            <p className="text-xs text-gray-400 mt-1">
              Identify compensation skew, pay parity outliers, and extreme variance per department.
            </p>
          </div>

          {/* Algorithm & Threshold Controls */}
          <div className="flex flex-wrap items-center gap-3">
            {/* Algorithm Switcher */}
            <div className="flex items-center bg-gray-950/90 border border-gray-800 rounded-xl p-1 text-xs">
              <button
                type="button"
                onClick={() => handleMethodChange('IQR')}
                className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
                  outlierMethod === 'IQR'
                    ? 'bg-indigo-600 text-white shadow-md'
                    : 'text-gray-400 hover:text-white'
                }`}
              >
                IQR Fence (1.5x)
              </button>
              <button
                type="button"
                onClick={() => handleMethodChange('Z_SCORE')}
                className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
                  outlierMethod === 'Z_SCORE'
                    ? 'bg-indigo-600 text-white shadow-md'
                    : 'text-gray-400 hover:text-white'
                }`}
              >
                Z-Score (σ)
              </button>
            </div>

            {/* Threshold Slider / Input */}
            <div className="flex items-center gap-2 bg-gray-950/90 border border-gray-800 rounded-xl px-3 py-1.5 text-xs text-gray-300">
              <Sliders className="w-3.5 h-3.5 text-indigo-400" />
              <label htmlFor="threshold-input" className="text-gray-400">
                Multiplier:
              </label>
              <input
                id="threshold-input"
                type="number"
                step="0.1"
                min="0.5"
                max="5.0"
                value={threshold}
                onChange={(e) => setThreshold(parseFloat(e.target.value) || 1.5)}
                className="w-14 px-2 py-0.5 bg-gray-900 border border-gray-700 rounded text-center text-white font-mono text-xs focus:outline-none focus:border-indigo-500"
              />
            </div>
          </div>
        </div>

        {/* Outlier Results Table */}
        {loadingOutliers ? (
          <div className="py-16 text-center text-gray-400">
            <div className="w-8 h-8 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin mx-auto mb-3" />
            <span>Scanning active workforce for compensation anomalies...</span>
          </div>
        ) : outlierReport?.outliers && outlierReport.outliers.length === 0 ? (
          <div className="py-12 text-center text-gray-400">
            <ShieldCheck className="w-12 h-12 text-emerald-400 mx-auto mb-3" />
            <h3 className="text-base font-bold text-white">No Compensation Anomalies Detected</h3>
            <p className="text-xs text-gray-400 mt-1">
              All active employee salaries fall within standard departmental bounds under the current {outlierMethod} threshold ({threshold}x).
            </p>
          </div>
        ) : (
          <div>
            <div className="flex items-center justify-between mb-3 text-xs text-gray-400">
              <span>
                Detected <strong className="text-amber-400">{outlierReport?.totalOutliersDetected}</strong> compensation outlier(s) using{' '}
                <strong className="text-white">{outlierMethod}</strong> algorithm ({threshold}x threshold)
              </span>
            </div>

            <div className="overflow-x-auto rounded-xl border border-gray-800">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-gray-800 bg-gray-950/80 font-semibold text-gray-400 uppercase tracking-wider">
                    <th className="py-3 px-4">Employee</th>
                    <th className="py-3 px-4">Department & Role</th>
                    <th className="py-3 px-4 text-right">Normalized Salary</th>
                    <th className="py-3 px-4 text-right">Dept Median</th>
                    <th className="py-3 px-4 text-right">Dept Bounds</th>
                    <th className="py-3 px-4 text-center">Type</th>
                    <th className="py-3 px-4">Reason / Explanation</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-800/60">
                  {outlierReport?.outliers.map((item) => (
                    <tr key={item.id} className="hover:bg-gray-800/30 transition-colors">
                      <td className="py-3 px-4 font-semibold text-white">
                        <div>{item.name}</div>
                        <div className="text-[10px] text-gray-500 font-mono">{item.email}</div>
                      </td>
                      <td className="py-3 px-4">
                        <div className="text-gray-200">{item.department}</div>
                        <div className="text-[10px] text-gray-500">{item.role}</div>
                      </td>
                      <td className="py-3 px-4 text-right font-mono font-bold text-amber-400">
                        {formatCurrency(item.normalizedSalary)}
                      </td>
                      <td className="py-3 px-4 text-right font-mono text-gray-300">
                        {formatCurrency(item.departmentMedian)}
                      </td>
                      <td className="py-3 px-4 text-right font-mono text-[11px] text-gray-400">
                        [{formatCurrency(item.departmentLowerFence)} - {formatCurrency(item.departmentUpperFence)}]
                      </td>
                      <td className="py-3 px-4 text-center">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            item.anomalyType === 'UPPER_OUTLIER'
                              ? 'bg-rose-500/10 text-rose-400 border border-rose-500/30'
                              : 'bg-blue-500/10 text-blue-400 border border-blue-500/30'
                          }`}
                        >
                          {item.anomalyType === 'UPPER_OUTLIER' ? 'Upper Outlier' : 'Lower Outlier'}
                        </span>
                      </td>
                      <td className="py-3 px-4 text-gray-300 text-[11px] leading-relaxed max-w-xs">
                        {item.reason}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}

export default InsightsPage
