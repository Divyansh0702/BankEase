import { useState } from 'react'
import { Calculator, CircleDollarSign } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateTime, money } from '../lib/format.js'
import '../components/Banking.css'

export default function LoansPage() {
  const { token } = useAuth()
  const { data: productsData, loading: productsLoading } = useApiData('/api/loans/products', token)
  const { data: applicationsData, loading: applicationsLoading, error, reload } = useApiData('/api/loans/applications', token)
  const products = productsData || []
  const [form, setForm] = useState({ productCode: '', amount: '', tenureMonths: '', monthlyIncome: '', purpose: '' })
  const [estimate, setEstimate] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const selectedProduct = products.find(product => product.code === form.productCode)

  function chooseProduct(code) {
    const product = products.find(item => item.code === code)
    setForm(current => ({ ...current, productCode: code, tenureMonths: product?.minTenureMonths || '' }))
    setEstimate(null)
  }

  async function calculateEstimate(event) {
    event.preventDefault(); setBusy(true); setNotice(null)
    try {
      const result = await apiRequest('/api/loans/estimate', { token, method: 'POST', body: JSON.stringify({ productCode: form.productCode, amount: form.amount, tenureMonths: Number(form.tenureMonths), monthlyIncome: form.monthlyIncome }) })
      setEstimate(result)
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  async function submitApplication(event) {
    event.preventDefault(); setBusy(true); setNotice(null)
    try {
      const result = await apiRequest('/api/loans/applications', { token, method: 'POST', body: JSON.stringify({ productCode: form.productCode, amount: form.amount, tenureMonths: Number(form.tenureMonths), monthlyIncome: form.monthlyIncome, purpose: form.purpose }) })
      setNotice({ kind: 'success', text: `Application submitted. Reference: ${result.reference}` }); setForm(current => ({ ...current, purpose: '' })); reload()
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  if (productsLoading || applicationsLoading) return <section className="workspace-page"><LoadingState>Loading loan services...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Credit services" title="Loans" subtitle="Eligibility and EMI values are illustrative; applications are simulated and subject to review." />
    <Notice>{error || (notice?.kind === 'error' ? notice.text : '')}</Notice><Notice kind="success">{notice?.kind === 'success' ? notice.text : ''}</Notice>
    <section className="workspace-section">
      <div className="section-title"><div><p className="eyebrow">Available products</p><h2>Explore loan options</h2></div></div>
      <div className="panel-grid">{products.map(product => <article className="product-card" key={product.code}><h3>{product.name}</h3><p>{product.eligibility}</p><div className="product-rate">{product.annualInterestRate}%</div><p>Annual interest · {product.minTenureMonths}–{product.maxTenureMonths} months</p><p>Minimum monthly income: {money(product.minMonthlyIncome)}</p></article>)}</div>
    </section>
    <div className="two-column-layout workspace-section">
      <section className="panel">
        <div className="panel-heading"><div><h2>Eligibility and EMI estimator</h2><p>The server calculates an illustrative fixed-rate EMI estimate.</p></div><span className="summary-icon"><Calculator size={17} /></span></div>
        <form className="workspace-form form-plain" onSubmit={calculateEstimate}>
          <div className="form-grid">
            <FormField label="Loan product" htmlFor="loan-product"><select id="loan-product" value={form.productCode} onChange={event => chooseProduct(event.target.value)} required><option value="">Choose product</option>{products.map(product => <option key={product.code} value={product.code}>{product.name}</option>)}</select></FormField>
            <FormField label="Loan amount (₹ INR)" htmlFor="loan-amount"><input id="loan-amount" type="number" min="1" step="0.01" value={form.amount} onChange={event => setForm({ ...form, amount: event.target.value })} required /></FormField>
            <FormField label="Tenure (months)" htmlFor="loan-tenure"><select id="loan-tenure" value={form.tenureMonths} onChange={event => setForm({ ...form, tenureMonths: event.target.value })} required><option value="">Select tenure</option>{selectedProduct && Array.from({ length: selectedProduct.maxTenureMonths - selectedProduct.minTenureMonths + 1 }, (_, index) => selectedProduct.minTenureMonths + index).map(month => <option key={month} value={month}>{month} months</option>)}</select></FormField>
            <FormField label="Monthly income (₹ INR)" htmlFor="monthly-income"><input id="monthly-income" type="number" min="0" step="0.01" value={form.monthlyIncome} onChange={event => setForm({ ...form, monthlyIncome: event.target.value })} required /></FormField>
          </div>
          <button className="bank-button" disabled={busy || !products.length}>{busy ? 'Calculating...' : 'Estimate eligibility and EMI'}</button>
        </form>
        {estimate && <div className="result-card estimate-result"><strong>{estimate.eligible ? 'Estimated eligible' : 'Not eligible'}</strong><span>Estimated EMI: {money(estimate.estimatedEmi)} / month</span><small>{estimate.reason} · Illustrative only</small></div>}
      </section>
      <section className="panel">
        <div className="panel-heading"><div><h2>Submit an application</h2><p>Applications are simulated and do not create a real loan.</p></div><span className="summary-icon"><CircleDollarSign size={17} /></span></div>
        <form className="workspace-form form-plain" onSubmit={submitApplication}>
          <div className="form-grid">
            <FormField label="Product" htmlFor="application-product"><select id="application-product" value={form.productCode} onChange={event => chooseProduct(event.target.value)} required><option value="">Choose product</option>{products.map(product => <option key={product.code} value={product.code}>{product.name}</option>)}</select></FormField>
            <FormField label="Loan amount (₹ INR)" htmlFor="application-amount"><input id="application-amount" type="number" min="1" step="0.01" value={form.amount} onChange={event => setForm({ ...form, amount: event.target.value })} required /></FormField>
            <FormField label="Tenure (months)" htmlFor="application-tenure"><input id="application-tenure" type="number" min={selectedProduct?.minTenureMonths || 1} max={selectedProduct?.maxTenureMonths || 600} value={form.tenureMonths} onChange={event => setForm({ ...form, tenureMonths: event.target.value })} required /></FormField>
            <FormField label="Monthly income (₹ INR)" htmlFor="application-income"><input id="application-income" type="number" min="0" step="0.01" value={form.monthlyIncome} onChange={event => setForm({ ...form, monthlyIncome: event.target.value })} required /></FormField>
            <FormField label="Purpose" htmlFor="application-purpose" className="full-width"><textarea id="application-purpose" maxLength="240" value={form.purpose} onChange={event => setForm({ ...form, purpose: event.target.value })} required /></FormField>
          </div>
          <button className="bank-button" disabled={busy || !products.length}>{busy ? 'Submitting...' : 'Submit simulated application'}</button>
        </form>
      </section>
    </div>
    <section className="workspace-section"><div className="section-title"><div><p className="eyebrow">Your applications</p><h2>Application status</h2></div></div>
      <Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'productName', label: 'Product' }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }, { key: 'tenureMonths', label: 'Tenure', render: row => `${row.tenureMonths} mo` }, { key: 'estimatedEmi', label: 'Illustrative EMI', align: 'right', render: row => money(row.estimatedEmi) }, { key: 'status', label: 'Status' }, { key: 'createdAt', label: 'Submitted', render: row => dateTime(row.createdAt) }]} rows={applicationsData || []} empty="No loan applications yet." />
    </section>
  </section>
}