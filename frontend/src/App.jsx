import { Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext.jsx'
import { useAuth } from './auth/useAuth.js'
import BankShell from './components/BankShell.jsx'
import AuthPage from './pages/AuthPage.jsx'
import AccountsPage from './pages/AccountsPage.jsx'
import AdminPage from './pages/AdminPage.jsx'
import BillsPage from './pages/BillsPage.jsx'
import Dashboard from './pages/Dashboard.jsx'
import InvestmentsPage from './pages/InvestmentsPage.jsx'
import LoansPage from './pages/LoansPage.jsx'
import ProfilePage from './pages/ProfilePage.jsx'
import TransactionsPage from './pages/TransactionsPage.jsx'
import TransfersPage from './pages/TransfersPage.jsx'

function AuthenticatedRoute({ children, role }) {
  const { token, customer } = useAuth()
  if (!token) return <Navigate to="/login" replace />
  if (role && customer?.role !== role) return <Navigate to="/dashboard" replace />
  return children
}

function AppRoutes() {
  const { token } = useAuth()

  return (
    <Routes>
      <Route path="/" element={<Navigate to={token ? '/dashboard' : '/login'} replace />} />
      <Route path="/login" element={token ? <Navigate to="/dashboard" replace /> : <AuthPage mode="login" />} />
      <Route path="/register" element={token ? <Navigate to="/dashboard" replace /> : <AuthPage mode="register" />} />
      <Route element={<AuthenticatedRoute><BankShell /></AuthenticatedRoute>}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/accounts" element={<AccountsPage />} />
        <Route path="/transfers" element={<TransfersPage />} />
        <Route path="/bills" element={<BillsPage />} />
        <Route path="/loans" element={<LoansPage />} />
        <Route path="/investments" element={<InvestmentsPage />} />
        <Route path="/transactions" element={<TransactionsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
        <Route path="/admin" element={<AuthenticatedRoute role="ADMIN"><AdminPage /></AuthenticatedRoute>} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default function App() {
  return <AuthProvider><AppRoutes /></AuthProvider>
}