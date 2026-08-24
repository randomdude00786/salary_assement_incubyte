import axiosClient from './axiosClient'
import type {
  CompensationSummaryResponse,
  OutlierReportResponse,
  OutlierMethod,
} from '../types'

export const analyticsApi = {
  /**
   * Fetch global and departmental compensation analytics in a target currency.
   */
  async getCompensationSummary(
    targetCurrency: string = 'USD',
    department?: string
  ): Promise<CompensationSummaryResponse> {
    const response = await axiosClient.get<CompensationSummaryResponse>(
      '/api/analytics/compensation-summary',
      {
        params: {
          targetCurrency,
          department: department || undefined,
        },
      }
    )
    return response.data
  },

  /**
   * Run IQR or Z-Score outlier and anomaly detection.
   */
  async getOutliers(
    method: OutlierMethod = 'IQR',
    threshold?: number,
    targetCurrency: string = 'USD'
  ): Promise<OutlierReportResponse> {
    const response = await axiosClient.get<OutlierReportResponse>('/api/analytics/outliers', {
      params: {
        method,
        threshold: threshold !== undefined ? threshold : undefined,
        targetCurrency,
      },
    })
    return response.data
  },
}

export default analyticsApi
