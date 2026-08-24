import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import ToastProvider from './context/ToastContext'
import CurrencyProvider from './context/CurrencyContext'
import Navbar from './components/navigation/Navbar'
import DirectoryPage from './pages/DirectoryPage'
import InsightsPage from './pages/InsightsPage'

export function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <CurrencyProvider>
          <div className="min-h-screen bg-gray-950 text-gray-100 flex flex-col font-sans selection:bg-indigo-500 selection:text-white">
            {/* Persistent Navigation */}
            <Navbar />

            {/* Main Route Content */}
            <main className="flex-1 w-full">
              <Routes>
                <Route path="/directory" element={<DirectoryPage />} />
                <Route path="/insights" element={<InsightsPage />} />
                <Route path="*" element={<Navigate to="/directory" replace />} />
              </Routes>
            </main>
          </div>
        </CurrencyProvider>
      </ToastProvider>
    </BrowserRouter>
  )
}

export default App
