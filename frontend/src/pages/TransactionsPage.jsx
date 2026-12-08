import { useMemo, useState } from 'react'
import { Download, Filter } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequestText } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateTime, downloadCsv, money } from '../lib/format.js'
import '../components/Banking.css'

const EMPTY_TRANSACTIONS = []

export default function TransactionsPage() {
  const { token } = useAuth()
  const { data: accountData } = useApiData('/api/accounts/me', token)
  const { data: transactionData, loading, error } = useApiData('/api/transactions', token)
  const accounts = accountData || []
  const transactions = transactionData ?? EMPTY_TRANSACTIONS
  const [accountNumber, setAccountNumber] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [direction, setDirection] = useState('ALL')
  const [notice, setNotice] = useState('')
  const selectedAccount = accountNumber || accounts[0]?.accountNumber || ''

  const filtered = useMemo(() => transactions.filter(item => {
    const time = new Date(item.createdAt).getTime()
    const afterFrom = !from || time >= new Date(`${from}T00:00:00`).getTime()
    const beforeTo = !to || time < new Date(`${to}T23:59:59.999`).getTime()
    return afterFrom && beforeTo && (direction === 'ALL' || item.direction === direction)
  }), [transactions, from, to, direction])

  async function exportCsv() {
    setNotice('')
    try {
      const query = new URLSearchParams({ accountNumber: selectedAccount })
      if (from) query.set('from', from)
      if (to) query.set('to', to)
      const csv = await apiRequestText(`/api/accounts/me/statement.csv?${query}`, { token })
      downloadCsv(csv)
    } catch (requestError) { setNotice(requestError.message) }
  }

  if (loading) return <section className="workspace-page"><LoadingState>Loading transaction history...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Activity" title="Transaction history" subtitle="Ledger entries are sourced from your account and grouped by their transaction reference." actions={<button className="bank-button secondary" type="button" disabled={!selectedAccount} onClick={exportCsv}><Download size={15} />Download CSV</button>} />
    <Notice>{error || notice}</Notice>
    <div className="filter-bar transaction-filters">
      <FormField label="Account" htmlFor="history-account"><select id="history-account" value={selectedAccount} onChange={event => setAccountNumber(event.target.value)}>{accounts.map(account => <option key={account.accountNumber} value={account.accountNumber}>{account.accountType} · •••• {account.accountNumber.slice(-4)}</option>)}</select></FormField>
      <FormField label="From date" htmlFor="history-from"><input id="history-from" type="date" value={from} onChange={event => setFrom(event.target.value)} /></FormField>
      <FormField label="To date" htmlFor="history-to"><input id="history-to" type="date" value={to} onChange={event => setTo(event.target.value)} /></FormField>
      <FormField label="Direction" htmlFor="history-direction"><select id="history-direction" value={direction} onChange={event => setDirection(event.target.value)}><option value="ALL">All activity</option><option value="CREDIT">Credits</option><option value="DEBIT">Debits</option></select></FormField>
      <span className="filter-count"><Filter size={14} />{filtered.length} entries</span>
    </div>
    <Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'kind', label: 'Type', render: row => row.kind?.replaceAll('_', ' ') }, { key: 'description', label: 'Description', className: 'description-cell' }, { key: 'direction', label: 'Direction' }, { key: 'createdAt', label: 'Date', render: row => dateTime(row.createdAt) }, { key: 'amount', label: 'Amount', align: 'right', render: row => <span className={row.direction === 'DEBIT' ? 'debit-text' : 'credit-text'}>{row.direction === 'DEBIT' ? '−' : '+'}{money(Math.abs(Number(row.amount)))}</span> }, { key: 'balanceAfter', label: 'Balance after', align: 'right', render: row => money(row.balanceAfter) }]} rows={filtered} empty="No transactions match these filters." />
  </section>
}