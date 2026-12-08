import { useEffect, useState } from 'react'
import { ArrowDownLeft, ArrowRight, ArrowUpRight, BadgeDollarSign, CreditCard, Plus, WalletCards } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest } from '../api/client.js'
import { money } from '../lib/format.js'
import '../components/Banking.css'

function date(value) {
  return value ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(value)) : '—'
}

export default function Dashboard() {
  const { token, customer } = useAuth()
  const [summary, setSummary] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    apiRequest('/api/dashboard/summary', { token })
      .then(data => { if (active) setSummary(data) })
      .catch(requestError => { if (active) setError(requestError.message) })
    return () => { active = false }
  }, [token])

  if (error) return <section className="workspace-page"><div className="notice error-notice">{error}</div></section>
  if (!summary) return <section className="workspace-page"><div className="loading-state">Loading your account overview...</div></section>

  const firstName = customer?.name?.trim().split(/\s+/)[0] || 'there'
  const accounts = summary.accounts || []
  const recent = summary.recentTransactions || []
  const totalInvested = (summary.investments || []).reduce((total, item) => total + Number(item.investedAmount || 0), 0)
  const pendingLoans = (summary.loanApplications || []).filter(item => item.status === 'PENDING').length

  return (
    <section className="workspace-page">
      <header className="page-heading dashboard-heading">
        <div><p className="eyebrow">Personal banking</p><h1>Good morning, {firstName}.</h1><p className="page-subtitle">Here is your financial snapshot.</p></div>
        <span className="secure-tag"><span />Secure session</span>
      </header>
      {summary.notice && <div className="notice info-notice">{summary.notice}</div>}
      <section className="dashboard-stats" aria-label="Financial summary">
        <article className="summary-card balance-summary"><span className="summary-icon"><WalletCards size={18} /></span><p>Total available balance</p><strong>{money(summary.totalBalance)}</strong><small>{accounts.length} linked {accounts.length === 1 ? 'account' : 'accounts'}</small></article>
        <article className="summary-card"><span className="summary-icon"><CreditCard size={18} /></span><p>Active accounts</p><strong>{accounts.length}</strong><small>Across your BankEase profile</small></article>
        <article className="summary-card"><span className="summary-icon"><BadgeDollarSign size={18} /></span><p>Loan applications</p><strong>{pendingLoans} pending</strong><small>{summary.loanApplications?.length || 0} total applications</small></article>
        <article className="summary-card"><span className="summary-icon"><ArrowUpRight size={18} /></span><p>Invested principal</p><strong>{money(totalInvested)}</strong><small>Simulated investments</small></article>
      </section>

      <section className="workspace-section">
        <div className="section-title"><div><p className="eyebrow">Your accounts</p><h2>Account overview</h2></div><Link className="text-link" to="/accounts">View statements <ArrowRight size={15} /></Link></div>
        <div className="account-grid">
          {accounts.map(account => <article className="account-card" key={account.accountNumber}>
            <div className="account-card-top"><span className="summary-icon"><WalletCards size={18} /></span><span className={`status-pill status-${account.accountStatus?.toLowerCase()}`}>{account.accountStatus}</span></div>
            <p className="account-type">{account.accountType} account</p><strong className="account-balance">{money(account.balance)}</strong>
            <div className="account-card-foot"><span>Account number</span><strong>•••• {account.accountNumber.slice(-4)}</strong></div>
          </article>)}
          {accounts.length === 0 && <div className="empty-state">No accounts are linked to your profile yet.</div>}
        </div>
      </section>

      <section className="workspace-section">
        <div className="section-title"><div><p className="eyebrow">Shortcuts</p><h2>What would you like to do?</h2></div></div>
        <div className="quick-action-grid">
          <Link to="/transfers" className="quick-action"><span className="action-icon"><ArrowUpRight size={18} /></span><span><strong>Transfer funds</strong><small>Send to a BankEase beneficiary</small></span><ArrowRight className="action-arrow" size={16} /></Link>
          <Link to="/bills" className="quick-action"><span className="action-icon"><CreditCard size={18} /></span><span><strong>Pay a bill</strong><small>Make a simulated payment</small></span><ArrowRight className="action-arrow" size={16} /></Link>
          <Link to="/loans" className="quick-action"><span className="action-icon"><BadgeDollarSign size={18} /></span><span><strong>Explore loans</strong><small>Estimate an illustrative EMI</small></span><ArrowRight className="action-arrow" size={16} /></Link>
          <Link to="/investments" className="quick-action"><span className="action-icon"><Plus size={18} /></span><span><strong>Start investing</strong><small>Explore simulated deposits</small></span><ArrowRight className="action-arrow" size={16} /></Link>
        </div>
      </section>

      <section className="workspace-section">
        <div className="section-title"><div><p className="eyebrow">Latest updates</p><h2>Recent account activity</h2></div><Link className="text-link" to="/transactions">All transactions <ArrowRight size={15} /></Link></div>
        <div className="table-wrap"><table className="data-table"><thead><tr><th>Activity</th><th>Reference</th><th>Date</th><th className="align-right">Amount</th></tr></thead><tbody>
          {recent.slice(0, 6).map((transaction, index) => <tr key={`${transaction.reference}-${transaction.direction}-${index}`}><td><span className="transaction-name"><span className={`transaction-icon ${transaction.direction === 'DEBIT' ? 'debit' : 'credit'}`}>{transaction.direction === 'DEBIT' ? <ArrowUpRight size={15} /> : <ArrowDownLeft size={15} />}</span><span><strong>{transaction.kind?.replaceAll('_', ' ')}</strong><small>{transaction.description}</small></span></span></td><td className="muted-cell">{transaction.reference}</td><td className="muted-cell">{date(transaction.createdAt)}</td><td className={`align-right amount-cell ${transaction.direction === 'DEBIT' ? 'debit-text' : 'credit-text'}`}>{money(Math.abs(Number(transaction.amount)))}</td></tr>)}
          {recent.length === 0 && <tr><td colSpan="4"><div className="empty-state">No transactions yet. Your account activity will appear here.</div></td></tr>}
        </tbody></table></div>
      </section>
    </section>
  )
}