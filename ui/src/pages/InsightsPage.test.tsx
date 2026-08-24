import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import { InsightsPage } from './InsightsPage'
import CurrencyProvider from '../context/CurrencyContext'
import ToastProvider from '../context/ToastContext'
import { analyticsApi } from '../api'
import type { CompensationSummaryResponse, OutlierReportResponse } from '../types'

vi.mock('../api', () => ({
  analyticsApi: {
    getCompensationSummary: vi.fn(),
    getOutliers: vi.fn(),
  },
}))

// Mock ResizeObserver for Recharts ResponsiveContainer
global.ResizeObserver = class {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const MOCK_SUMMARY: CompensationSummaryResponse = {
  targetCurrency: 'USD',
  totalHeadcount: 10000,
  totalPayroll: 1248500000,
  metrics: {
    mean: 124850,
    median: 118000,
    standardDeviation: 38450,
    min: 42000,
    max: 485000,
    p25: 92000,
    p50: 118000,
    p75: 154000,
    p90: 192000,
  },
  departmentBreakdown: [
    {
      department: 'Engineering',
      headcount: 3400,
      meanSalary: 148500,
      medianSalary: 142000,
      p25Salary: 115000,
      p75Salary: 178000,
      totalPayroll: 504900000,
    },
  ],
}

const MOCK_OUTLIER_REPORT: OutlierReportResponse = {
  detectionMethod: 'IQR',
  multiplierThreshold: 1.5,
  targetCurrency: 'USD',
  totalOutliersDetected: 1,
  outliers: [
    {
      id: 104,
      name: 'Alexander Vance',
      email: 'alex.vance@acme.corp',
      department: 'Customer Support',
      country: 'USA',
      role: 'Support Specialist',
      rawSalary: 345000,
      currency: 'USD',
      normalizedSalary: 345000,
      departmentMedian: 62000,
      departmentLowerFence: 35000,
      departmentUpperFence: 98500,
      anomalyType: 'UPPER_OUTLIER',
      severityScore: 3.82,
      reason: 'Base salary is 3.5x higher than Department Upper Fence ($98,500.00)',
    },
  ],
}

describe('InsightsPage Component', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(analyticsApi.getCompensationSummary).mockResolvedValue(MOCK_SUMMARY)
    vi.mocked(analyticsApi.getOutliers).mockResolvedValue(MOCK_OUTLIER_REPORT)
  })

  it('renders summary percentiles and KPI metrics', async () => {
    render(
      <ToastProvider>
        <CurrencyProvider>
          <InsightsPage />
        </CurrencyProvider>
      </ToastProvider>
    )

    await waitFor(() => {
      expect(screen.getByText('10,000')).toBeInTheDocument()
      expect(screen.getByText('USD 1,248,500,000')).toBeInTheDocument()
      expect(screen.getByText('USD 124,850')).toBeInTheDocument()
      expect(screen.getByText('USD 118,000')).toBeInTheDocument()
    })
  })

  it('renders detected outlier items and explanations', async () => {
    render(
      <ToastProvider>
        <CurrencyProvider>
          <InsightsPage />
        </CurrencyProvider>
      </ToastProvider>
    )

    await waitFor(() => {
      expect(screen.getByText('Alexander Vance')).toBeInTheDocument()
      expect(screen.getByText('alex.vance@acme.corp')).toBeInTheDocument()
      expect(screen.getByText('USD 345,000')).toBeInTheDocument()
      expect(screen.getByText('Upper Outlier')).toBeInTheDocument()
      expect(
        screen.getByText(
          'Base salary is 3.5x higher than Department Upper Fence ($98,500.00)'
        )
      ).toBeInTheDocument()
    })
  })
})
