import axiosClient from './axiosClient'
import type {
  Employee,
  CreateEmployeeRequest,
  UpdateEmployeeRequest,
  EmployeeFilterParams,
  EmployeeMetadata,
  PageResponse,
} from '../types'

export const employeeApi = {
  /**
   * Fetch paginated and filtered list of employees.
   */
  async getEmployees(params: EmployeeFilterParams = {}): Promise<PageResponse<Employee>> {
    const response = await axiosClient.get<PageResponse<Employee>>('/api/employees', {
      params,
    })
    return response.data
  },

  /**
   * Fetch a single employee profile by ID.
   */
  async getEmployeeById(id: number): Promise<Employee> {
    const response = await axiosClient.get<Employee>(`/api/employees/${id}`)
    return response.data
  },

  /**
   * Create a new employee record.
   */
  async createEmployee(data: CreateEmployeeRequest): Promise<Employee> {
    const response = await axiosClient.post<Employee>('/api/employees', data)
    return response.data
  },

  /**
   * Update an existing employee record.
   */
  async updateEmployee(id: number, data: UpdateEmployeeRequest): Promise<Employee> {
    const response = await axiosClient.put<Employee>(`/api/employees/${id}`, data)
    return response.data
  },

  /**
   * Soft deactivate an employee (active = false).
   */
  async deactivateEmployee(id: number): Promise<Employee> {
    const response = await axiosClient.patch<Employee>(`/api/employees/${id}/deactivate`)
    return response.data
  },

  /**
   * Delete / soft-deactivate an employee record.
   */
  async deleteEmployee(id: number): Promise<void> {
    await axiosClient.delete(`/api/employees/${id}`)
  },

  /**
   * Fetch distinct departments, countries, roles, currencies, and headcount metrics.
   */
  async getEmployeeMetadata(): Promise<EmployeeMetadata> {
    const response = await axiosClient.get<EmployeeMetadata>('/api/employees/metadata')
    return response.data
  },
}

export default employeeApi
