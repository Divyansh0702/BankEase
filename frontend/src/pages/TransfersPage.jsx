import { useRef, useState } from 'react'
import { ArrowDownUp, Check, Trash2 } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest, createIdempotencyKey } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import { dateTime, money } from '../lib/format.js'
import '../components/Banking.css'

export default function TransfersPage() {
  const { token } = useAuth()
  const { data: accountsData } = useApiData('/api/accounts/me', token)
  const { data: beneficiariesData, loading, error, reload: reloadBeneficiaries } = useApiData('/api/beneficiaries', token)
  const { data: historyData, reload: reloadHistory } = useApiData('/api/transfers', token)
  const accounts = accountsData ?? []
  const beneficiaries = beneficiariesData || []
  const [accountNumber, setAccountNumber] = useState('')
  const [addForm, setAddForm] = useState({ accountNumber: '', nickname: '' })
  const [form, setForm] = useState({ beneficiaryId: '', amount: '', type: 'IMMEDIATE', scheduledFor: '', remarks: '' })
  const [review, setReview] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const transferKey = useRef(createIdempotencyKey())

  const activeAccountNumber = accountNumber || accounts[0]?.accountNumber || ''

  async function addBeneficiary(event) {
    event.preventDefault()
    setBusy(true); setNotice(null)
    try {
      await apiRequest('/api/beneficiaries', { token, method: 'POST', body: JSON.stringify(addForm) })
      setAddForm({ accountNumber: '', nickname: '' }); reloadBeneficiaries()
      setNotice({ kind: 'success', text: 'Beneficiary added.' })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  async function removeBeneficiary(id) {
    setBusy(true); setNotice(null)
    try {
      await apiRequest(`/api/beneficiaries/${id}`, { token, method: 'DELETE' })
      reloadBeneficiaries(); setNotice({ kind: 'success', text: 'Beneficiary removed.' })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  function reviewTransfer(event) {
    event.preventDefault()
    const beneficiary = beneficiaries.find(item => String(item.id) === form.beneficiaryId)
    if (!beneficiary) return setNotice({ kind: 'error', text: 'Select a saved beneficiary before reviewing.' })
    if (form.type === 'SCHEDULED' && !form.scheduledFor) return setNotice({ kind: 'error', text: 'Choose a scheduled date and time.' })
    setNotice(null)
    setReview({ ...form, beneficiary, senderAccountNumber: activeAccountNumber })
  }

  async function confirmTransfer() {
    setBusy(true); setNotice(null)
    const body = {
      senderAccountNumber: review.senderAccountNumber,
      beneficiaryId: Number(review.beneficiaryId),
      amount: review.amount,
      type: review.type,
      ...(review.type === 'SCHEDULED' ? { scheduledFor: new Date(review.scheduledFor).toISOString() } : {}),
      remarks: review.remarks,
    }
    try {
      const result = await apiRequest('/api/transfers', { token, method: 'POST', headers: { 'Idempotency-Key': transferKey.current }, body: JSON.stringify(body) })
      setReview(null); setForm({ beneficiaryId: '', amount: '', type: 'IMMEDIATE', scheduledFor: '', remarks: '' }); reloadHistory()
      transferKey.current = createIdempotencyKey()
      setNotice({ kind: 'success', text: `${result.message} Reference: ${result.reference}` })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  const selectedAccount = accounts.find(account => account.accountNumber === activeAccountNumber)
  if (loading) return <section className="workspace-page"><LoadingState>Loading beneficiaries...</LoadingState></section>

  return <section className="workspace-page">
    <PageHeading eyebrow="Move money" title="BankEase transfers" subtitle="Transfers are simulated between BankEase accounts. Review details before confirming." />
    <Notice>{error || (notice?.kind === 'error' ? notice.text : '')}</Notice><Notice kind="success">{notice?.kind === 'success' ? notice.text : ''}</Notice>
    <div className="notice warning-notice">Scheduled transfers are recorded as simulations only. They are not automatically executed.</div>
    <div className="two-column-layout">
      <section className="panel">
        <div className="panel-heading"><div><h2>New transfer</h2><p>Transfer limits and available balance are validated by the server.</p></div><span className="summary-icon"><ArrowDownUp size={17} /></span></div>
        {!review ? <form className="workspace-form form-plain" onSubmit={reviewTransfer}>
          <div className="form-grid">
            <FormField label="From account" htmlFor="sender-account"><select id="sender-account" value={activeAccountNumber} onChange={event => setAccountNumber(event.target.value)} required>{accounts.map(account => <option key={account.accountNumber} value={account.accountNumber}>{account.accountType} · •••• {account.accountNumber.slice(-4)}</option>)}</select><small className="field-hint">Available: {money(selectedAccount?.balance)}</small></FormField>
            <FormField label="Beneficiary" htmlFor="beneficiary"><select id="beneficiary" value={form.beneficiaryId} onChange={event => setForm({ ...form, beneficiaryId: event.target.value })} required><option value="">Choose beneficiary</option>{beneficiaries.map(item => <option key={item.id} value={item.id}>{item.nickname} · •••• {item.accountNumber.slice(-4)}</option>)}</select></FormField>
            <FormField label="Transfer amount (₹ INR)" htmlFor="transfer-amount"><input id="transfer-amount" type="number" min="0.01" step="0.01" inputMode="decimal" value={form.amount} onChange={event => setForm({ ...form, amount: event.target.value })} required /></FormField>
            <FormField label="Transfer type" htmlFor="transfer-type"><select id="transfer-type" value={form.type} onChange={event => setForm({ ...form, type: event.target.value })}><option value="IMMEDIATE">Immediate</option><option value="SCHEDULED">Scheduled simulation</option></select></FormField>
            {form.type === 'SCHEDULED' && <FormField label="Scheduled for" htmlFor="scheduled-for" className="full-width"><input id="scheduled-for" type="datetime-local" value={form.scheduledFor} onChange={event => setForm({ ...form, scheduledFor: event.target.value })} required /></FormField>}
            <FormField label="Remarks" htmlFor="transfer-remarks" className="full-width"><input id="transfer-remarks" maxLength="240" value={form.remarks} onChange={event => setForm({ ...form, remarks: event.target.value })} placeholder="Optional note" /></FormField>
          </div>
          <div className="form-actions"><button className="bank-button" disabled={busy || !beneficiaries.length}><Check size={15} />Review transfer</button></div>
          {!beneficiaries.length && <small className="field-hint">Add an active BankEase beneficiary to begin.</small>}
        </form> : <div className="confirm-box"><div className="panel-heading"><div><h2>Review transfer</h2><p>Confirm the destination and amount.</p></div></div>
          <dl className="confirm-list"><div><dt>From</dt><dd>•••• {review.senderAccountNumber.slice(-4)}</dd></div><div><dt>To</dt><dd>{review.beneficiary.nickname} · •••• {review.beneficiary.accountNumber.slice(-4)}</dd></div><div><dt>Amount</dt><dd>{money(review.amount)}</dd></div><div><dt>Type</dt><dd>{review.type === 'SCHEDULED' ? 'Scheduled simulation' : 'Immediate simulated transfer'}</dd></div>{review.scheduledFor && <div><dt>Scheduled for</dt><dd>{new Date(review.scheduledFor).toLocaleString()}</dd></div>}</dl>
          <div className="form-actions"><button className="bank-button" type="button" disabled={busy} onClick={confirmTransfer}>{busy ? 'Processing...' : 'Confirm transfer'}</button><button className="bank-button secondary" type="button" disabled={busy} onClick={() => setReview(null)}>Back to edit</button></div>
        </div>}
      </section>
      <section className="panel">
        <div className="panel-heading"><div><h2>Manage beneficiaries</h2><p>Only saved BankEase accounts can receive transfers.</p></div></div>
        <form className="inline-form" onSubmit={addBeneficiary}>
          <FormField label="12-digit account number" htmlFor="beneficiary-account"><input id="beneficiary-account" inputMode="numeric" pattern="[0-9]{12}" minLength="12" maxLength="12" value={addForm.accountNumber} onChange={event => setAddForm({ ...addForm, accountNumber: event.target.value })} required /></FormField>
          <FormField label="Nickname" htmlFor="beneficiary-name"><input id="beneficiary-name" maxLength="80" value={addForm.nickname} onChange={event => setAddForm({ ...addForm, nickname: event.target.value })} required /></FormField>
          <button className="bank-button" type="submit" disabled={busy}>Add</button>
        </form>
        <div className="beneficiary-list">{beneficiaries.map(item => <div className="beneficiary-row" key={item.id}><span className="beneficiary-avatar">{item.nickname.charAt(0).toUpperCase()}</span><span className="beneficiary-copy"><strong>{item.nickname}</strong><small>•••• {item.accountNumber.slice(-4)} · {item.accountType}</small></span><button className="bank-button danger compact" type="button" disabled={busy} title="Remove beneficiary" onClick={() => removeBeneficiary(item.id)}><Trash2 size={13} /></button></div>)}{!beneficiaries.length && <div className="empty-state">No saved beneficiaries.</div>}</div>
      </section>
    </div>
    <section className="workspace-section"><div className="section-title"><div><p className="eyebrow">History</p><h2>Recent transfers</h2></div></div>
      <Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'receiverAccountNumber', label: 'Destination', render: row => `•••• ${row.receiverAccountNumber.slice(-4)}` }, { key: 'type', label: 'Type', render: row => row.type === 'SCHEDULED' ? 'Scheduled simulation' : 'Immediate' }, { key: 'status', label: 'Status' }, { key: 'createdAt', label: 'Created', render: row => dateTime(row.createdAt) }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }]} rows={historyData || []} empty="No transfers have been made." />
    </section>
  </section>
}