import axios, { type AxiosError } from 'axios'
import type { ApiErrorResponse } from '../types'

const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

export const axiosClient = axios.create({
  baseURL: BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

// Response interceptor for unified API error processing
axiosClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorResponse>) => {
    if (error.response?.data) {
      const errorData = error.response.data
      const message = errorData.message || errorData.error || 'An unexpected error occurred'
      return Promise.reject(new Error(message))
    }

    if (error.request) {
      return Promise.reject(
        new Error('Unable to connect to the ACME Salary backend service. Please ensure it is running on port 8080.')
      )
    }

    return Promise.reject(error)
  }
)

export default axiosClient
