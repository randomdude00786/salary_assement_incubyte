import React from 'react'
import { Building2 } from 'lucide-react'

export interface HeaderProps {
  title?: string
  subtitle?: string
}

export const Header: React.FC<HeaderProps> = ({
  title = 'ACME Salary & Compensation Management',
  subtitle = 'Enterprise Global Compensation Analytics & Anomaly Detection',
}) => {
  return (
    <header className="border-b border-gray-800 bg-gray-900/50 backdrop-blur px-6 py-4">
      <div className="max-w-7xl mx-auto flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="p-2 bg-indigo-600/20 text-indigo-400 rounded-lg border border-indigo-500/30">
            <Building2 className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white tracking-tight">{title}</h1>
            <p className="text-xs text-gray-400">{subtitle}</p>
          </div>
        </div>
      </div>
    </header>
  )
}

export default Header
