import axiosClient from './axiosClient'
import type {
  ExchangeRatesResponse,
  CurrencyConversionRequest,
  CurrencyConversionResponse,
} from '../types'

export const exchangeRateApi = {
  /**
   * Fetch all supported currency exchange rates relative to USD base.
   */
  async getExchangeRates(): Promise<ExchangeRatesResponse> {
    const response = await axiosClient.get<ExchangeRatesResponse>('/api/exchange-rates')
    return response.data
  },

  /**
   * Convert an amount between two currencies.
   */
  async convertCurrency(
    data: CurrencyConversionRequest
  ): Promise<CurrencyConversionResponse> {
    const response = await axiosClient.post<CurrencyConversionResponse>(
      '/api/exchange-rates/convert',
      data
    )
    return response.data
  },
}

export default exchangeRateApi
