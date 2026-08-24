import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { EmployeeTable } from './EmployeeTable'
import type { Employee } from '../../types'

const MOCK_EMPLOYEES: Employee[] = [
  {
    id: 1,
    firstName: 'Marcus',
    lastName: 'Aurelius',
    email: 'marcus.aurelius@acme.corp',
    department: 'Leadership',
    country: 'ITA',
    role: 'Chief Executive',
    salary: 350000,
    currency: 'EUR',
    normalizedSalaryUSD: 379750,
    active: true,
    createdAt: '2026-08-25T01:00:00Z',
    updatedAt: '2026-08-25T01:00:00Z',
    version: 0,
  },
  {
    id: 2,
    firstName: 'Ada',
    lastName: 'Lovelace',
    email: 'ada.lovelace@acme.corp',
    department: 'Engineering',
    country: 'GBR',
    role: 'Lead Architect',
    salary: 180000,
    currency: 'GBP',
    normalizedSalaryUSD: 228600,
    active: false,
    createdAt: '2026-08-25T01:00:00Z',
    updatedAt: '2026-08-25T01:00:00Z',
    version: 0,
  },
]

const DEFAULT_PAGE_INFO = {
  pageNumber: 0,
  pageSize: 10,
  totalElements: 2,
  totalPages: 1,
  first: true,
  last: true,
  hasNext: false,
  hasPrevious: false,
}

describe('EmployeeTable Component', () => {
  it('renders mock employee records correctly with names, departments, roles, and status', () => {
    render(
      <EmployeeTable
        employees={MOCK_EMPLOYEES}
        loading={false}
        pageInfo={DEFAULT_PAGE_INFO}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={vi.fn()}
      />
    )

    // Check Marcus Aurelius
    expect(screen.getByText('Marcus Aurelius')).toBeInTheDocument()
    expect(screen.getByText('marcus.aurelius@acme.corp')).toBeInTheDocument()
    expect(screen.getByText('Leadership')).toBeInTheDocument()
    expect(screen.getByText('Chief Executive')).toBeInTheDocument()
    expect(screen.getByText('Active')).toBeInTheDocument()

    // Check Ada Lovelace
    expect(screen.getByText('Ada Lovelace')).toBeInTheDocument()
    expect(screen.getByText('ada.lovelace@acme.corp')).toBeInTheDocument()
    expect(screen.getByText('Engineering')).toBeInTheDocument()
    expect(screen.getByText('Lead Architect')).toBeInTheDocument()
    expect(screen.getByText('Inactive')).toBeInTheDocument()
  })

  it('clicking a table row triggers onEditEmployee callback with correct employee data', () => {
    const onEditEmployeeMock = vi.fn()

    render(
      <EmployeeTable
        employees={MOCK_EMPLOYEES}
        loading={false}
        pageInfo={DEFAULT_PAGE_INFO}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={onEditEmployeeMock}
        onDeactivateEmployee={vi.fn()}
      />
    )

    const marcusRow = screen.getByTestId('employee-row-1')
    fireEvent.click(marcusRow)

    expect(onEditEmployeeMock).toHaveBeenCalledTimes(1)
    expect(onEditEmployeeMock).toHaveBeenCalledWith(MOCK_EMPLOYEES[0])
  })

  it('clicking the Deactivate button fires onDeactivateEmployee callback with the targeted employee', () => {
    const onDeactivateMock = vi.fn()

    render(
      <EmployeeTable
        employees={MOCK_EMPLOYEES}
        loading={false}
        pageInfo={DEFAULT_PAGE_INFO}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={onDeactivateMock}
      />
    )

    // Marcus is active so he has a deactivate button with aria-label
    const deactivateBtn = screen.getByLabelText('Deactivate Marcus Aurelius')
    expect(deactivateBtn).toBeInTheDocument()

    fireEvent.click(deactivateBtn)

    expect(onDeactivateMock).toHaveBeenCalledTimes(1)
    expect(onDeactivateMock).toHaveBeenCalledWith(MOCK_EMPLOYEES[0])
  })

  it('inactive employees do not show a Deactivate button', () => {
    render(
      <EmployeeTable
        employees={MOCK_EMPLOYEES}
        loading={false}
        pageInfo={DEFAULT_PAGE_INFO}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={vi.fn()}
      />
    )

    // Ada Lovelace is inactive, so no deactivate button should exist for her
    expect(screen.queryByLabelText('Deactivate Ada Lovelace')).not.toBeInTheDocument()
  })

  it('renders loading state when loading is true', () => {
    render(
      <EmployeeTable
        employees={[]}
        loading={true}
        pageInfo={DEFAULT_PAGE_INFO}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={vi.fn()}
      />
    )

    expect(screen.getByText('Loading employee records...')).toBeInTheDocument()
  })

  it('renders empty state message when no employees match filters', () => {
    render(
      <EmployeeTable
        employees={[]}
        loading={false}
        pageInfo={{ ...DEFAULT_PAGE_INFO, totalElements: 0, totalPages: 0 }}
        onPageChange={vi.fn()}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={vi.fn()}
      />
    )

    expect(screen.getByText('No employees found')).toBeInTheDocument()
  })

  it('calls onPageChange when navigation buttons are clicked', () => {
    const onPageChangeMock = vi.fn()

    const multiPageInfo = {
      pageNumber: 1,
      pageSize: 10,
      totalElements: 30,
      totalPages: 3,
      first: false,
      last: false,
      hasNext: true,
      hasPrevious: true,
    }

    render(
      <EmployeeTable
        employees={MOCK_EMPLOYEES}
        loading={false}
        pageInfo={multiPageInfo}
        onPageChange={onPageChangeMock}
        onPageSizeChange={vi.fn()}
        onEditEmployee={vi.fn()}
        onDeactivateEmployee={vi.fn()}
      />
    )

    const prevBtn = screen.getByLabelText('Previous page')
    const nextBtn = screen.getByLabelText('Next page')

    fireEvent.click(prevBtn)
    expect(onPageChangeMock).toHaveBeenCalledWith(0)

    fireEvent.click(nextBtn)
    expect(onPageChangeMock).toHaveBeenCalledWith(2)
  })
})
