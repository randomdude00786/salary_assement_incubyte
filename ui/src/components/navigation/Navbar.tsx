import React, { useEffect, useState } from 'react'
import { NavLink } from 'react-router-dom'
import { Building2, Users, BarChart3, Globe } from 'lucide-react'
import { useCurrency } from '../../context/CurrencyContext'
import axiosClient from '../../api/axiosClient'

export const Navbar: React.FC = () => {
  const { targetCurrency, setTargetCurrency, availableCurrencies } = useCurrency()
  const [isHealthy, setIsHealthy] = useState<boolean | null>(null)

  useEffect(() => {
    const checkHealth = async () => {
      try {
        const res = await axiosClient.get('/actuator/health')
        setIsHealthy(res.data?.status === 'UP')
      } catch {
        setIsHealthy(false)
      }
    }
    checkHealth()
    const interval = setInterval(checkHealth, 30000)
    return () => clearInterval(interval)
  }, [])

  return (
    <nav className="sticky top-0 z-30 bg-gray-900/80 backdrop-blur-md border-b border-gray-800/80 shadow-md">
      <div className="max-w-7xl mx-auto px-4 sm:px-6">
        <div className="flex items-center justify-between h-16">
          {/* Logo & Brand */}
          <div className="flex items-center gap-8">
            <NavLink to="/directory" className="flex items-center gap-3 group">
              <div className="p-2 bg-gradient-to-tr from-indigo-600 to-indigo-500 text-white rounded-xl shadow-lg shadow-indigo-600/30 group-hover:scale-105 transition-transform">
                <Building2 className="w-5 h-5" />
              </div>
              <div>
                <span className="text-base font-bold text-white tracking-tight flex items-center gap-1.5">
                  ACME <span className="text-indigo-400 font-normal">Salary & Comp</span>
                </span>
                <span className="hidden sm:block text-[10px] text-gray-400 uppercase tracking-widest font-mono">
                  Enterprise Analytics
                </span>
              </div>
            </NavLink>

            {/* Navigation Links */}
            <div className="hidden md:flex items-center gap-1.5">
              <NavLink
                to="/directory"
                className={({ isActive }) =>
                  `flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-semibold transition-all ${
                    isActive
                      ? 'bg-indigo-600/20 text-indigo-400 border border-indigo-500/30 shadow-sm'
                      : 'text-gray-400 hover:text-gray-200 hover:bg-gray-800/60'
                  }`
                }
              >
                <Users className="w-4 h-4" />
                Employee Directory
              </NavLink>

              <NavLink
                to="/insights"
                className={({ isActive }) =>
                  `flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-semibold transition-all ${
                    isActive
                      ? 'bg-indigo-600/20 text-indigo-400 border border-indigo-500/30 shadow-sm'
                      : 'text-gray-400 hover:text-gray-200 hover:bg-gray-800/60'
                  }`
                }
              >
                <BarChart3 className="w-4 h-4" />
                Insights & Outliers
              </NavLink>
            </div>
          </div>

          {/* Right Controls: Health & Currency */}
          <div className="flex items-center gap-3 sm:gap-4">
            {/* System Health Badge */}
            <div className="hidden sm:flex items-center gap-1.5 px-2.5 py-1 bg-gray-950/60 border border-gray-800 rounded-lg text-xs">
              <span
                className={`w-2 h-2 rounded-full ${
                  isHealthy === true
                    ? 'bg-emerald-400 animate-pulse'
                    : isHealthy === false
                    ? 'bg-rose-500'
                    : 'bg-yellow-400'
                }`}
              />
              <span className="text-gray-400 font-mono text-[11px]">
                {isHealthy === true ? 'Backend 200 OK' : isHealthy === false ? 'Offline' : 'Connecting'}
              </span>
            </div>

            {/* Currency Selector */}
            <div className="flex items-center gap-1.5 bg-gray-950/80 border border-gray-800 rounded-xl px-2.5 py-1.5 text-xs text-gray-300">
              <Globe className="w-3.5 h-3.5 text-indigo-400" />
              <label htmlFor="currency-select" className="sr-only">
                Target Currency
              </label>
              <select
                id="currency-select"
                value={targetCurrency}
                onChange={(e) => setTargetCurrency(e.target.value)}
                className="bg-transparent text-white font-mono font-semibold focus:outline-none cursor-pointer text-xs"
                aria-label="Select Target Currency"
              >
                {availableCurrencies.map((cur) => (
                  <option key={cur} value={cur} className="bg-gray-900 text-white">
                    {cur}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </div>

        {/* Mobile Navigation bar */}
        <div className="flex md:hidden items-center justify-around border-t border-gray-800/60 py-2">
          <NavLink
            to="/directory"
            className={({ isActive }) =>
              `flex items-center gap-1.5 text-xs font-semibold px-3 py-1.5 rounded-lg ${
                isActive ? 'text-indigo-400 bg-indigo-500/10' : 'text-gray-400'
              }`
            }
          >
            <Users className="w-3.5 h-3.5" />
            Directory
          </NavLink>
          <NavLink
            to="/insights"
            className={({ isActive }) =>
              `flex items-center gap-1.5 text-xs font-semibold px-3 py-1.5 rounded-lg ${
                isActive ? 'text-indigo-400 bg-indigo-500/10' : 'text-gray-400'
              }`
            }
          >
            <BarChart3 className="w-3.5 h-3.5" />
            Insights
          </NavLink>
        </div>
      </div>
    </nav>
  )
}

export default Navbar
