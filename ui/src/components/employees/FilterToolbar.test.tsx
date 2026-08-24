import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { FilterToolbar } from './FilterToolbar'
import type { EmployeeFilterParams } from '../../types'

describe('FilterToolbar Component', () => {
  const initialParams: EmployeeFilterParams = {
    page: 0,
    size: 10,
    sortBy: 'id',
    sortDir: 'asc',
    name: '',
    department: '',
    country: '',
  }

  it('renders search input and filter dropdowns', () => {
    render(
      <FilterToolbar
        filterParams={initialParams}
        onFilterChange={vi.fn()}
        onReset={vi.fn()}
      />
    )

    expect(
      screen.getByPlaceholderText('Search by first or last name...')
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Filter by department')).toBeInTheDocument()
    expect(screen.getByLabelText('Filter by country')).toBeInTheDocument()
    expect(screen.getByLabelText('Sort by column')).toBeInTheDocument()
  })

  it('fires onFilterChange when department dropdown changes', () => {
    const onFilterChangeMock = vi.fn()

    render(
      <FilterToolbar
        filterParams={initialParams}
        onFilterChange={onFilterChangeMock}
        onReset={vi.fn()}
        availableDepartments={['Engineering', 'Product']}
      />
    )

    const deptSelect = screen.getByLabelText('Filter by department')
    fireEvent.change(deptSelect, { target: { value: 'Engineering' } })

    expect(onFilterChangeMock).toHaveBeenCalledWith({
      department: 'Engineering',
    })
  })

  it('debounces text search input before calling onFilterChange', async () => {
    const onFilterChangeMock = vi.fn()

    render(
      <FilterToolbar
        filterParams={initialParams}
        onFilterChange={onFilterChangeMock}
        onReset={vi.fn()}
      />
    )

    const searchInput = screen.getByPlaceholderText(
      'Search by first or last name...'
    )
    fireEvent.change(searchInput, { target: { value: 'Alexander' } })

    // Before debounce delay (350ms)
    expect(onFilterChangeMock).not.toHaveBeenCalledWith({ name: 'Alexander' })

    // Wait for debounce
    await waitFor(
      () => {
        expect(onFilterChangeMock).toHaveBeenCalledWith({ name: 'Alexander' })
      },
      { timeout: 600 }
    )
  })

  it('calls onReset when reset button is clicked', () => {
    const onResetMock = vi.fn()

    render(
      <FilterToolbar
        filterParams={{ ...initialParams, name: 'Alice', department: 'HR' }}
        onFilterChange={vi.fn()}
        onReset={onResetMock}
      />
    )

    const resetBtn = screen.getByTitle('Reset all filters')
    fireEvent.click(resetBtn)

    expect(onResetMock).toHaveBeenCalledTimes(1)
  })
})
