import { useState, useEffect, useCallback } from 'react'
import { employeeApi } from '../api'
import type {
  Employee,
  EmployeeFilterParams,
  PageResponse,
  UpdateEmployeeRequest,
  CreateEmployeeRequest,
} from '../types'

export interface UseEmployeesReturn {
  employees: Employee[]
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
  loading: boolean
  error: string | null
  filterParams: EmployeeFilterParams
  setFilter: (params: Partial<EmployeeFilterParams>) => void
  resetFilters: () => void
  setPage: (pageNumber: number) => void
  setPageSize: (pageSize: number) => void
  setSorting: (sortBy: string, sortDir?: 'asc' | 'desc') => void
  createEmployee: (data: CreateEmployeeRequest) => Promise<Employee>
  updateEmployee: (id: number, data: UpdateEmployeeRequest) => Promise<Employee>
  deactivateEmployee: (id: number) => Promise<Employee>
  deleteEmployee: (id: number) => Promise<void>
  refresh: () => Promise<void>
}

const DEFAULT_FILTER_PARAMS: EmployeeFilterParams = {
  page: 0,
  size: 10,
  sortBy: 'id',
  sortDir: 'asc',
  name: '',
  department: '',
  country: '',
  role: '',
}

export function useEmployees(initialParams?: EmployeeFilterParams): UseEmployeesReturn {
  const [filterParams, setFilterParams] = useState<EmployeeFilterParams>({
    ...DEFAULT_FILTER_PARAMS,
    ...initialParams,
  })

  const [employees, setEmployees] = useState<Employee[]>([])
  const [pageInfo, setPageInfo] = useState<UseEmployeesReturn['pageInfo']>({
    pageNumber: 0,
    pageSize: 10,
    totalElements: 0,
    totalPages: 0,
    first: true,
    last: true,
    hasNext: false,
    hasPrevious: false,
  })

  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)

  const fetchEmployees = useCallback(
    async (params: EmployeeFilterParams) => {
      setLoading(true)
      setError(null)
      try {
        const cleanParams: EmployeeFilterParams = { ...params }
        if (!cleanParams.name) delete cleanParams.name
        if (!cleanParams.department) delete cleanParams.department
        if (!cleanParams.country) delete cleanParams.country
        if (!cleanParams.role) delete cleanParams.role
        if (cleanParams.minSalary === undefined) delete cleanParams.minSalary
        if (cleanParams.maxSalary === undefined) delete cleanParams.maxSalary

        const data: PageResponse<Employee> = await employeeApi.getEmployees(cleanParams)
        setEmployees(data.content || [])
        setPageInfo({
          pageNumber: data.pageNumber,
          pageSize: data.pageSize,
          totalElements: data.totalElements,
          totalPages: data.totalPages,
          first: data.first,
          last: data.last,
          hasNext: data.hasNext,
          hasPrevious: data.hasPrevious,
        })
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Failed to fetch employees'
        setError(msg)
        setEmployees([])
      } finally {
        setLoading(false)
      }
    },
    []
  )

  useEffect(() => {
    fetchEmployees(filterParams)
  }, [filterParams, fetchEmployees])

  const setFilter = useCallback((params: Partial<EmployeeFilterParams>) => {
    setFilterParams((prev) => ({
      ...prev,
      ...params,
      page: 0, // Reset to page 0 whenever filter conditions change
    }))
  }, [])

  const resetFilters = useCallback(() => {
    setFilterParams({
      ...DEFAULT_FILTER_PARAMS,
      size: filterParams.size || 10,
    })
  }, [filterParams.size])

  const setPage = useCallback((pageNumber: number) => {
    setFilterParams((prev) => ({
      ...prev,
      page: pageNumber,
    }))
  }, [])

  const setPageSize = useCallback((pageSize: number) => {
    setFilterParams((prev) => ({
      ...prev,
      size: pageSize,
      page: 0,
    }))
  }, [])

  const setSorting = useCallback((sortBy: string, sortDir?: 'asc' | 'desc') => {
    setFilterParams((prev) => {
      const nextDir =
        sortDir || (prev.sortBy === sortBy && prev.sortDir === 'asc' ? 'desc' : 'asc')
      return {
        ...prev,
        sortBy,
        sortDir: nextDir,
        page: 0,
      }
    })
  }, [])

  const createEmployee = useCallback(
    async (data: CreateEmployeeRequest): Promise<Employee> => {
      const created = await employeeApi.createEmployee(data)
      await fetchEmployees(filterParams)
      return created
    },
    [fetchEmployees, filterParams]
  )

  const updateEmployee = useCallback(
    async (id: number, data: UpdateEmployeeRequest): Promise<Employee> => {
      const updated = await employeeApi.updateEmployee(id, data)
      // Optimistically update local array
      setEmployees((prev) => prev.map((emp) => (emp.id === id ? updated : emp)))
      return updated
    },
    []
  )

  const deactivateEmployee = useCallback(
    async (id: number): Promise<Employee> => {
      const deactivated = await employeeApi.deactivateEmployee(id)
      setEmployees((prev) => prev.map((emp) => (emp.id === id ? deactivated : emp)))
      return deactivated
    },
    []
  )

  const deleteEmployee = useCallback(
    async (id: number): Promise<void> => {
      await employeeApi.deleteEmployee(id)
      await fetchEmployees(filterParams)
    },
    [fetchEmployees, filterParams]
  )

  const refresh = useCallback(async () => {
    await fetchEmployees(filterParams)
  }, [fetchEmployees, filterParams])

  return {
    employees,
    pageInfo,
    loading,
    error,
    filterParams,
    setFilter,
    resetFilters,
    setPage,
    setPageSize,
    setSorting,
    createEmployee,
    updateEmployee,
    deactivateEmployee,
    deleteEmployee,
    refresh,
  }
}

export default useEmployees
