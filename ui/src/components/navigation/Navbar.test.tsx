import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { BrowserRouter } from 'react-router-dom'
import { Navbar } from './Navbar'
import CurrencyProvider from '../../context/CurrencyContext'

describe('Navbar Component', () => {
  it('renders navigation brand and route links', () => {
    render(
      <BrowserRouter>
        <CurrencyProvider>
          <Navbar />
        </CurrencyProvider>
      </BrowserRouter>
    )

    expect(screen.getByText('ACME')).toBeInTheDocument()
    expect(screen.getAllByText(/Directory/i).length).toBeGreaterThan(0)
    expect(screen.getAllByText(/Insights/i).length).toBeGreaterThan(0)
    expect(screen.getByLabelText('Select Target Currency')).toBeInTheDocument()
  })

  it('renders all currency options in the selector', () => {
    render(
      <BrowserRouter>
        <CurrencyProvider>
          <Navbar />
        </CurrencyProvider>
      </BrowserRouter>
    )

    const select = screen.getByLabelText('Select Target Currency') as HTMLSelectElement
    expect(select.value).toBe('USD')

    const options = Array.from(select.options).map((o) => o.value)
    expect(options).toContain('USD')
    expect(options).toContain('EUR')
    expect(options).toContain('GBP')
    expect(options).toContain('JPY')
    expect(options).toContain('INR')
  })
})
