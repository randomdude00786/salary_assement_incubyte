import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, act, waitFor } from '@testing-library/react'
import { useEmployees } from './useEmployees'
import { employeeApi } from '../api'
import type { PageResponse, Employee } from '../types'

vi.mock('../api', () => ({
  employeeApi: {
    getEmployees: vi.fn(),
    createEmployee: vi.fn(),
    updateEmployee: vi.fn(),
    deactivateEmployee: vi.fn(),
    deleteEmployee: vi.fn(),
  },
}))

const MOCK_PAGE_RESPONSE: PageResponse<Employee> = {
  content: [
    {
      id: 101,
      firstName: 'Alan',
      lastName: 'Turing',
      email: 'alan.turing@acme.corp',
      department: 'Engineering',
      country: 'GBR',
      role: 'Principal Scientist',
      salary: 220000,
      currency: 'GBP',
      normalizedSalaryUSD: 279400,
      active: true,
      createdAt: '2026-08-25T01:00:00Z',
      updatedAt: '2026-08-25T01:00:00Z',
      version: 0,
    },
  ],
  pageNumber: 0,
  pageSize: 10,
  totalElements: 1,
  totalPages: 1,
  first: true,
  last: true,
  hasNext: false,
  hasPrevious: false,
}

describe('useEmployees Custom Hook', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(employeeApi.getEmployees).mockResolvedValue(MOCK_PAGE_RESPONSE)
  })

  it('fetches employees on initial mount', async () => {
    const { result } = renderHook(() => useEmployees())

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
      expect(result.current.employees).toHaveLength(1)
      expect(result.current.employees[0].firstName).toBe('Alan')
      expect(result.current.pageInfo.totalElements).toBe(1)
    })

    expect(employeeApi.getEmployees).toHaveBeenCalledWith({
      page: 0,
      size: 10,
      sortBy: 'id',
      sortDir: 'asc',
    })
  })

  it('updates filter params and triggers refetch', async () => {
    const { result } = renderHook(() => useEmployees())

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    act(() => {
      result.current.setFilter({ department: 'Engineering', name: 'Alan' })
    })

    await waitFor(() => {
      expect(employeeApi.getEmployees).toHaveBeenCalledWith({
        page: 0,
        size: 10,
        sortBy: 'id',
        sortDir: 'asc',
        department: 'Engineering',
        name: 'Alan',
      })
    })
  })

  it('deactivates an employee and optimistically updates state', async () => {
    const deactivatedEmp: Employee = {
      ...MOCK_PAGE_RESPONSE.content[0],
      active: false,
    }
    vi.mocked(employeeApi.deactivateEmployee).mockResolvedValue(deactivatedEmp)

    const { result } = renderHook(() => useEmployees())

    await waitFor(() => {
      expect(result.current.employees).toHaveLength(1)
    })

    await act(async () => {
      await result.current.deactivateEmployee(101)
    })

    expect(employeeApi.deactivateEmployee).toHaveBeenCalledWith(101)
    expect(result.current.employees[0].active).toBe(false)
  })
})
