import { useRef, useState } from 'react'
import { ReceiptText, Zap } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest, createIdempotencyKey } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateTime, money } from '../lib/format.js'
import '../components/Banking.css'

const categories = [
  ['ELECTRICITY', 'Electricity'], ['WATER', 'Water'], ['GAS', 'Gas'], ['MOBILE', 'Mobile recharge'], ['BROADBAND', 'Broadband'],
]

export default function BillsPage() {
  const { token } = useAuth()
  const { data: accountsData } = useApiData('/api/accounts/me', token)
  const { data: historyData, loading, error, reload } = useApiData('/api/bill-payments', token)
  const accounts = accountsData || []
  const [form, setForm] = useState({ accountNumber: '', category: 'ELECTRICITY', billReference: '', amount: '' })
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const [receipt, setReceipt] = useState(null)
  const paymentKey = useRef(createIdempotencyKey())

  const activeAccount = form.accountNumber || accounts[0]?.accountNumber || ''
  const selectedAccount = accounts.find(account => account.accountNumber === activeAccount)

  async function payBill(event) {
    event.preventDefault()
    setBusy(true); setNotice(null); setReceipt(null)
    try {
      const result = await apiRequest('/api/bill-payments', {
        token, method: 'POST', headers: { 'Idempotency-Key': paymentKey.current },
        body: JSON.stringify({ ...form, accountNumber: activeAccount }),
      })
      setReceipt(result); setForm(current => ({ ...current, billReference: '', amount: '' })); reload()
      paymentKey.current = createIdempotencyKey()
      setNotice({ kind: 'success', text: `Simulated bill payment completed. Reference: ${result.reference}` })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  async function loadReceipt(reference) {
    try {
      setReceipt(await apiRequest(`/api/bill-payments/${encodeURIComponent(reference)}/receipt`, { token }))
      setNotice(null)
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
  }

  if (loading) return <section className="workspace-page"><LoadingState>Loading bill payment history...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Payments" title="Bill payments" subtitle="Simulated payments are recorded in your account ledger. No external provider is contacted." />
    <Notice>{error || (notice?.kind === 'error' ? notice.text : '')}</Notice><Notice kind="success">{notice?.kind === 'success' ? notice.text : ''}</Notice>
    <div className="two-column-layout">
      <section className="panel">
        <div className="panel-heading"><div><h2>Make a payment</h2><p>The server checks account ownership, balance and configured limits.</p></div><span className="summary-icon"><Zap size={17} /></span></div>
        <form className="workspace-form form-plain" onSubmit={payBill}>
          <div className="form-grid">
            <FormField label="Pay from" htmlFor="bill-account"><select id="bill-account" value={activeAccount} onChange={event => setForm({ ...form, accountNumber: event.target.value })} required>{accounts.map(account => <option key={account.accountNumber} value={account.accountNumber}>{account.accountType} · •••• {account.accountNumber.slice(-4)}</option>)}</select><small className="field-hint">Available: {money(selectedAccount?.balance)}</small></FormField>
            <FormField label="Category" htmlFor="bill-category"><select id="bill-category" value={form.category} onChange={event => setForm({ ...form, category: event.target.value })}>{categories.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></FormField>
            <FormField label="Bill reference" htmlFor="bill-reference"><input id="bill-reference" maxLength="100" value={form.billReference} onChange={event => setForm({ ...form, billReference: event.target.value })} placeholder="Provider reference" required /></FormField>
            <FormField label="Amount (₹ INR)" htmlFor="bill-amount"><input id="bill-amount" type="number" min="0.01" step="0.01" inputMode="decimal" value={form.amount} onChange={event => setForm({ ...form, amount: event.target.value })} required /></FormField>
          </div>
          <button className="bank-button" disabled={busy || !accounts.length}>{busy ? 'Processing...' : 'Review and pay'}</button>
        </form>
      </section>
      <section className="panel">
        <div className="panel-heading"><div><h2>Payment receipt</h2><p>Receipt details are loaded from your payment history.</p></div><span className="summary-icon"><ReceiptText size={17} /></span></div>
        {receipt ? <dl className="confirm-list"><div><dt>Reference</dt><dd>{receipt.reference}</dd></div><div><dt>Category</dt><dd>{categories.find(([key]) => key === receipt.category)?.[1] || receipt.category}</dd></div><div><dt>Bill reference</dt><dd>{receipt.billReference}</dd></div><div><dt>Amount</dt><dd>{money(receipt.amount)}</dd></div><div><dt>Status</dt><dd>{receipt.status}</dd></div><div><dt>Paid at</dt><dd>{dateTime(receipt.paidAt)}</dd></div><div><dt>Mode</dt><dd>Simulated</dd></div></dl> : <div className="empty-state">Choose “Receipt” from a previous payment.</div>}
      </section>
    </div>
    <section className="workspace-section"><div className="section-title"><div><p className="eyebrow">History</p><h2>Previous payments</h2></div></div>
      <Table columns={[{ key: 'reference', label: 'Receipt reference' }, { key: 'category', label: 'Category', render: row => categories.find(([key]) => key === row.category)?.[1] || row.category }, { key: 'billReference', label: 'Bill reference' }, { key: 'paidAt', label: 'Paid at', render: row => dateTime(row.paidAt) }, { key: 'status', label: 'Status' }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }, { key: 'receiptAction', label: '', render: row => <button className="bank-button secondary compact" type="button" onClick={() => loadReceipt(row.reference)}>Receipt</button> }]} rows={historyData || []} empty="No simulated bill payments yet." />
    </section>
  </section>
}