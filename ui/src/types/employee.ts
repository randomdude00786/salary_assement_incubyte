export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface Employee {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  department: string;
  country: string;
  role: string;
  salary: number;
  currency: string;
  normalizedSalaryUSD: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface CreateEmployeeRequest {
  firstName: string;
  lastName: string;
  email: string;
  department: string;
  country: string;
  role: string;
  salary: number;
  currency: string;
  active?: boolean;
}

export interface UpdateEmployeeRequest {
  firstName: string;
  lastName: string;
  email: string;
  department: string;
  country: string;
  role: string;
  salary: number;
  currency: string;
  active?: boolean;
}

export interface EmployeeFilterParams {
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
  name?: string;
  department?: string;
  country?: string;
  role?: string;
  minSalary?: number;
  maxSalary?: number;
  activeOnly?: boolean;
}

export interface EmployeeMetadata {
  departments: string[];
  countries: string[];
  roles: string[];
  currencies: string[];
  activeHeadcount: number;
  totalHeadcount: number;
}
