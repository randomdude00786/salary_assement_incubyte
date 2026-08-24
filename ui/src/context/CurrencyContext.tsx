import React, { createContext, useContext, useState } from 'react'

interface CurrencyContextType {
  targetCurrency: string
  setTargetCurrency: (currency: string) => void
  availableCurrencies: string[]
}

const CurrencyContext = createContext<CurrencyContextType | undefined>(undefined)

const DEFAULT_CURRENCIES = ['USD', 'EUR', 'GBP', 'JPY', 'INR', 'CAD', 'AUD', 'CHF']

export const CurrencyProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [targetCurrency, setTargetCurrency] = useState<string>('USD')

  return (
    <CurrencyContext.Provider
      value={{
        targetCurrency,
        setTargetCurrency,
        availableCurrencies: DEFAULT_CURRENCIES,
      }}
    >
      {children}
    </CurrencyContext.Provider>
  )
}

export function useCurrency(): CurrencyContextType {
  const context = useContext(CurrencyContext)
  if (!context) {
    throw new Error('useCurrency must be used within a CurrencyProvider')
  }
  return context
}

export default CurrencyProvider
