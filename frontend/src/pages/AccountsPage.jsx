import { useState } from 'react'
import { Download, FileText } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest, apiRequestText } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateTime, downloadCsv, money } from '../lib/format.js'
import '../components/Banking.css'

export default function AccountsPage() {
  const { token } = useAuth()
  const { data: accountsData, loading, error } = useApiData('/api/accounts/me', token)
  const accounts = accountsData ?? []
  const [selectedAccount, setSelectedAccount] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [statement, setStatement] = useState(null)
  const [statementLoading, setStatementLoading] = useState(false)
  const [message, setMessage] = useState(null)

  const activeAccountNumber = selectedAccount || accounts[0]?.accountNumber || ''

  function statementQuery() {
    const query = new URLSearchParams({ accountNumber: activeAccountNumber })
    if (from) query.set('from', from)
    if (to) query.set('to', to)
    return query.toString()
  }

  async function loadStatement() {
    if (!activeAccountNumber) return
    setStatementLoading(true)
    setMessage(null)
    try {
      const result = await apiRequest(`/api/accounts/me/statement?${statementQuery()}`, { token })
      setStatement(result)
    } catch (requestError) {
      setMessage({ kind: 'error', text: requestError.message })
    } finally {
      setStatementLoading(false)
    }
  }

  async function exportStatement() {
    if (!activeAccountNumber) return
    setStatementLoading(true)
    setMessage(null)
    try {
      const csv = await apiRequestText(`/api/accounts/me/statement.csv?${statementQuery()}`, { token })
      downloadCsv(csv)
    } catch (requestError) {
      setMessage({ kind: 'error', text: requestError.message })
    } finally {
      setStatementLoading(false)
    }
  }

  if (loading) return <section className="workspace-page"><LoadingState>Loading your accounts...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Account management" title="Your accounts" subtitle="Balances and statements are retrieved from your authenticated account records." />
    <Notice>{error}</Notice><Notice kind={message?.kind}>{message?.text}</Notice>
    <div className="account-grid">
      {accounts.map(account => <article className="account-card" key={account.accountNumber}>
        <div className="account-card-top"><span className="summary-icon"><FileText size={18} /></span><span className="status-pill">{account.accountStatus}</span></div>
        <p className="account-type">{account.accountType} account</p><strong className="account-balance">{money(account.balance)}</strong>
        <div className="account-card-foot"><span>Account number</span><strong>{account.accountNumber}</strong></div>
        <div className="account-card-foot"><span>Available balance</span><strong>{money(account.balance)}</strong></div>
      </article>)}
    </div>
    <section className="workspace-section panel">
      <div className="panel-heading"><div><h2>Account statement</h2><p>Filter ledger activity by date and export a CSV statement.</p></div></div>
      <div className="filter-bar">
        <div className="form-field"><label htmlFor="statement-account">Account</label><select id="statement-account" value={activeAccountNumber} onChange={event => setSelectedAccount(event.target.value)}>{accounts.map(account => <option key={account.accountNumber} value={account.accountNumber}>{account.accountType} · •••• {account.accountNumber.slice(-4)}</option>)}</select></div>
        <div className="form-field"><label htmlFor="statement-from">From</label><input id="statement-from" type="date" value={from} onChange={event => setFrom(event.target.value)} /></div>
        <div className="form-field"><label htmlFor="statement-to">To</label><input id="statement-to" type="date" value={to} onChange={event => setTo(event.target.value)} /></div>
        <button className="bank-button" type="button" disabled={!activeAccountNumber || statementLoading} onClick={loadStatement}>Show statement</button>
        <button className="bank-button secondary" type="button" disabled={!activeAccountNumber || statementLoading} onClick={exportStatement}><Download size={15} />CSV</button>
      </div>
      {statementLoading && <LoadingState>Retrieving statement...</LoadingState>}
      {statement && !statementLoading && <Table columns={[
        { key: 'description', label: 'Description' }, { key: 'reference', label: 'Reference' },
        { key: 'createdAt', label: 'Date', render: row => dateTime(row.createdAt) },
        { key: 'balanceAfter', label: 'Balance after', align: 'right', render: row => money(row.balanceAfter) },
        { key: 'amount', label: 'Amount', align: 'right', render: row => <span className={row.direction === 'DEBIT' ? 'debit-text' : 'credit-text'}>{row.direction === 'DEBIT' ? '−' : '+'}{money(Math.abs(Number(row.amount)))}</span> },
      ]} rows={statement} empty="No ledger activity in this date range." />}
    </section>
  </section>
}