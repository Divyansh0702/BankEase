import { NavLink, Outlet } from 'react-router-dom'
import { Activity, BadgeDollarSign, Banknote, CreditCard, Fingerprint, LayoutDashboard, LogOut, Shield, UserRound, WalletCards } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import ThemeToggle from './ThemeToggle.jsx'
import './Banking.css'

const navigation = [
  { to: '/dashboard', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/accounts', label: 'Accounts', icon: WalletCards },
  { to: '/transfers', label: 'Transfers', icon: Banknote },
  { to: '/bills', label: 'Bill payments', icon: CreditCard },
  { to: '/loans', label: 'Loans', icon: BadgeDollarSign },
  { to: '/investments', label: 'Investments', icon: Activity },
  { to: '/transactions', label: 'Transactions', icon: Fingerprint },
]

export default function BankShell() {
  const { customer, logout } = useAuth()
  const firstName = customer?.name?.trim().split(/\s+/)[0] || 'Customer'

  return (
    <div className="bank-layout">
      <aside className="bank-sidebar">
        <NavLink className="bank-brand" to="/dashboard"><span className="bank-brand-mark"><Fingerprint size={19} /></span><span>BankEase</span></NavLink>
        <div className="bank-nav-label">Banking</div>
        <nav className="bank-navigation" aria-label="Banking navigation">
          {navigation.map(({ to, label, icon: Icon, end }) => <NavLink key={to} to={to} end={end} className={({ isActive }) => `bank-nav-link${isActive ? ' active' : ''}`}><Icon size={17} />{label}</NavLink>)}
        </nav>
        <div className="bank-sidebar-foot">
          <NavLink to="/profile" className={({ isActive }) => `bank-nav-link${isActive ? ' active' : ''}`}><UserRound size={17} />Profile & security</NavLink>
          {customer?.role === 'ADMIN' && <NavLink to="/admin" className={({ isActive }) => `bank-nav-link${isActive ? ' active' : ''}`}><Shield size={17} />Administration</NavLink>}
          <div className="bank-user">
            <span className="bank-avatar">{firstName.charAt(0).toUpperCase()}</span>
            <span className="bank-user-copy"><strong>{customer?.name || firstName}</strong><small>{customer?.role || 'CUSTOMER'}</small></span>
            <button type="button" className="bank-icon-button" title="Sign out" aria-label="Sign out" onClick={logout}><LogOut size={16} /></button>
          </div>
        </div>
      </aside>
      <div className="bank-main">
        <div className="bank-desktop-toolbar"><span>BankEase online</span><ThemeToggle /></div>
        <header className="bank-mobile-header">
          <NavLink className="bank-brand" to="/dashboard"><span className="bank-brand-mark"><Fingerprint size={19} /></span><span>BankEase</span></NavLink>
          <ThemeToggle />
          <button type="button" className="bank-icon-button mobile-logout" title="Sign out" aria-label="Sign out" onClick={logout}><LogOut size={17} /></button>
        </header>
        <nav className="bank-mobile-nav" aria-label="Banking navigation">
          {navigation.map(({ to, label, icon: Icon, end }) => <NavLink key={to} to={to} end={end} className={({ isActive }) => `bank-mobile-link${isActive ? ' active' : ''}`}><Icon size={16} /><span>{label}</span></NavLink>)}
          <NavLink to="/profile" className={({ isActive }) => `bank-mobile-link${isActive ? ' active' : ''}`}><UserRound size={16} /><span>Profile</span></NavLink>
          {customer?.role === 'ADMIN' && <NavLink to="/admin" className={({ isActive }) => `bank-mobile-link${isActive ? ' active' : ''}`}><Shield size={16} /><span>Admin</span></NavLink>}
        </nav>
        <main className="bank-content"><Outlet /></main>
      </div>
    </div>
  )
}