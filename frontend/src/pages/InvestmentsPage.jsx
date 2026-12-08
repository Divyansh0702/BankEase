import { useRef, useState } from 'react'
import { CalendarClock, PiggyBank } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest, createIdempotencyKey } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateOnly, dateTime, money } from '../lib/format.js'
import '../components/Banking.css'

export default function InvestmentsPage() {
  const { token } = useAuth()
  const { data: accountsData } = useApiData('/api/accounts/me', token)
  const { data: productsData, loading: productsLoading } = useApiData('/api/investments/products', token)
  const { data: investmentsData, loading: investmentsLoading, error, reload } = useApiData('/api/investments', token)
  const accounts = accountsData || []
  const products = productsData || []
  const [form, setForm] = useState({ accountNumber: '', type: 'FIXED_DEPOSIT', amount: '', tenureMonths: '' })
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const [created, setCreated] = useState(null)
  const investmentKey = useRef(createIdempotencyKey())
  const accountNumber = form.accountNumber || accounts[0]?.accountNumber || ''
  const selectedProduct = products.find(product => product.type === form.type)
  const selectedAccount = accounts.find(account => account.accountNumber === accountNumber)

  async function createInvestment(event) {
    event.preventDefault(); setBusy(true); setNotice(null); setCreated(null)
    try {
      const result = await apiRequest('/api/investments', {
        token, method: 'POST', headers: { 'Idempotency-Key': investmentKey.current },
        body: JSON.stringify({ ...form, accountNumber, tenureMonths: Number(form.tenureMonths) }),
      })
      setCreated(result); setNotice({ kind: 'success', text: `Simulated investment created. Reference: ${result.reference}` }); reload()
      investmentKey.current = createIdempotencyKey()
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  if (productsLoading || investmentsLoading) return <section className="workspace-page"><LoadingState>Loading investment products...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Savings and investing" title="Investments" subtitle="Simulated deposits debit your BankEase account. Rates and maturity values are illustrative, not guaranteed." />
    <Notice>{error || (notice?.kind === 'error' ? notice.text : '')}</Notice><Notice kind="success">{notice?.kind === 'success' ? notice.text : ''}</Notice>
    <div className="panel-grid">
      {products.map(product => <article className="product-card" key={product.type}><h3>{product.type === 'FIXED_DEPOSIT' ? 'Fixed deposit' : 'Recurring deposit'}</h3><div className="product-rate">{product.annualInterestRate}%</div><p>Annual illustrative rate</p><p>Available terms: {product.availableTenuresMonths.join(', ')} months</p><p className="formula-text">{product.maturityFormula}</p></article>)}
    </div>
    <div className="two-column-layout workspace-section">
      <section className="panel">
        <div className="panel-heading"><div><h2>Open a simulated deposit</h2><p>{form.type === 'RECURRING_DEPOSIT' ? 'Amount is the monthly contribution.' : 'Amount is the one-time principal.'} Balance and limits are checked by the server.</p></div><span className="summary-icon"><PiggyBank size={17} /></span></div>
        <form className="workspace-form form-plain" onSubmit={createInvestment}>
          <div className="form-grid">
            <FormField label="Account" htmlFor="investment-account"><select id="investment-account" value={accountNumber} onChange={event => setForm({ ...form, accountNumber: event.target.value })} required>{accounts.map(account => <option key={account.accountNumber} value={account.accountNumber}>{account.accountType} · •••• {account.accountNumber.slice(-4)}</option>)}</select><small className="field-hint">Available: {money(selectedAccount?.balance)}</small></FormField>
            <FormField label="Product" htmlFor="investment-type"><select id="investment-type" value={form.type} onChange={event => setForm({ ...form, type: event.target.value, tenureMonths: '' })}>{products.map(product => <option key={product.type} value={product.type}>{product.type === 'FIXED_DEPOSIT' ? 'Fixed deposit' : 'Recurring deposit'}</option>)}</select></FormField>
            <FormField label={form.type === 'RECURRING_DEPOSIT' ? 'Monthly contribution (₹ INR)' : 'Principal amount (₹ INR)'} htmlFor="investment-amount"><input id="investment-amount" type="number" min="1" step="0.01" inputMode="decimal" value={form.amount} onChange={event => setForm({ ...form, amount: event.target.value })} required /></FormField>
            <FormField label="Tenure" htmlFor="investment-tenure"><select id="investment-tenure" value={form.tenureMonths} onChange={event => setForm({ ...form, tenureMonths: event.target.value })} required><option value="">Choose term</option>{selectedProduct?.availableTenuresMonths.map(months => <option key={months} value={months}>{months} months</option>)}</select></FormField>
          </div>
          <button className="bank-button" disabled={busy || !accounts.length}>{busy ? 'Creating...' : 'Create simulated deposit'}</button>
        </form>
        {created && <div className="result-card investment-result"><strong>Illustrative maturity: {money(created.maturityAmount)}</strong><span>Estimated date: {dateOnly(created.maturityDate)}</span><small>Reference {created.reference} · no external investment product is created.</small></div>}
      </section>
      <section className="panel investment-note"><div className="panel-heading"><div><h2>How estimates work</h2><p>Formula supplied by the backend product catalogue.</p></div><span className="summary-icon"><CalendarClock size={17} /></span></div><p>{selectedProduct?.maturityFormula || 'Select a deposit product to view its maturity formula.'}</p><small>Actual returns can differ. This is a local simulation.</small></section>
    </div>
    <section className="workspace-section"><div className="section-title"><div><p className="eyebrow">Portfolio</p><h2>Your simulated investments</h2></div></div>
      <Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'type', label: 'Product', render: row => row.type === 'FIXED_DEPOSIT' ? 'Fixed deposit' : 'Recurring deposit' }, { key: 'investedAmount', label: 'Principal', align: 'right', render: row => money(row.investedAmount) }, { key: 'monthlyContribution', label: 'Monthly', align: 'right', render: row => row.monthlyContribution ? money(row.monthlyContribution) : '—' }, { key: 'tenureMonths', label: 'Term', render: row => `${row.tenureMonths} months` }, { key: 'maturityAmount', label: 'Illustrative maturity', align: 'right', render: row => money(row.maturityAmount) }, { key: 'maturityDate', label: 'Maturity date', render: row => dateOnly(row.maturityDate) }, { key: 'status', label: 'Status' }, { key: 'createdAt', label: 'Created', render: row => dateTime(row.createdAt) }]} rows={investmentsData || []} empty="No simulated deposits yet." />
    </section>
  </section>
}