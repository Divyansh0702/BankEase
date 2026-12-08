import { useEffect, useState } from 'react'
import { Check, Shield, X } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest } from '../api/client.js'
import { dateTime, money } from '../lib/format.js'
import { LoadingState, Notice, PageHeading, Table } from '../components/Common.jsx'
import '../components/Banking.css'

const reportPaths = {
  overview: '/api/admin/overview',
  customers: '/api/admin/customers',
  accounts: '/api/admin/accounts',
  transfers: '/api/admin/transfers',
  bills: '/api/admin/bill-payments',
  audit: '/api/admin/audit',
  loans: '/api/admin/loans',
}

export default function AdminPage() {
  const { token } = useAuth()
  const [reports, setReports] = useState(null)
  const [loading, setLoading] = useState(true)
  const [busyLoan, setBusyLoan] = useState(null)
  const [notice, setNotice] = useState(null)
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all(Object.entries(reportPaths).map(async ([key, path]) => [key, await apiRequest(path, { token })]))
      .then(entries => { if (active) setReports(Object.fromEntries(entries)) })
      .catch(error => { if (active) setNotice({ kind: 'error', text: error.message }) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, revision])

  async function decideLoan(application, status) {
    const defaultReason = status === 'REJECTED' ? 'Does not meet illustrative eligibility.' : 'Illustrative approval.'
    const reason = window.prompt(`${status === 'APPROVED' ? 'Approval' : 'Rejection'} reason:`, defaultReason)
    if (reason === null) return
    if (status === 'REJECTED' && !reason.trim()) {
      setNotice({ kind: 'error', text: 'A rejection reason is required.' })
      return
    }
    setBusyLoan(application.id); setNotice(null)
    try {
      await apiRequest(`/api/admin/loans/${application.id}/decision`, {
        token, method: 'PATCH', body: JSON.stringify({ status, reason }),
      })
      setNotice({ kind: 'success', text: `Application ${application.reference} marked ${status.toLowerCase()}.` })
      setRevision(value => value + 1)
    } catch (error) { setNotice({ kind: 'error', text: error.message }) }
    finally { setBusyLoan(null) }
  }

  if (loading) return <section className="workspace-page"><LoadingState>Loading administrative reports...</LoadingState></section>
  const overview = reports?.overview || {}
  return <section className="workspace-page">
    <PageHeading eyebrow="Restricted workspace" title="Administration" subtitle="Administrative actions are enforced by Spring Security and recorded in the audit history." actions={<span className="secure-tag"><Shield size={14} />ADMIN access</span>} />
    <Notice>{notice?.kind === 'error' ? notice.text : ''}</Notice><Notice kind="success">{notice?.kind === 'success' ? notice.text : ''}</Notice>
    <div className="admin-metrics">
      {[['Customers', overview.customers], ['Accounts', overview.accounts], ['Transfers', overview.transfers], ['Bill payments', overview.billPayments], ['Pending loans', overview.pendingLoans], ['Audit events', overview.auditEvents]].map(([label, value]) => <article className="admin-metric" key={label}><span>{label}</span><strong>{value ?? '—'}</strong></article>)}
    </div>
    <section className="workspace-section panel">
      <div className="panel-heading"><div><h2>Loan applications</h2><p>Approve or reject pending simulated applications. Decisions are audited.</p></div></div>
      <Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'productName', label: 'Product' }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }, { key: 'tenureMonths', label: 'Tenure', render: row => `${row.tenureMonths} months` }, { key: 'estimatedEmi', label: 'EMI estimate', align: 'right', render: row => money(row.estimatedEmi) }, { key: 'status', label: 'Status' }, { key: 'createdAt', label: 'Applied', render: row => dateTime(row.createdAt) }, { key: 'actions', label: 'Decision', render: row => row.status !== 'PENDING' ? <span className="muted-cell">{row.decisionReason || 'Decided'}</span> : <span className="table-actions"><button className="bank-button compact" type="button" disabled={busyLoan === row.id} title="Approve" onClick={() => decideLoan(row, 'APPROVED')}><Check size={13} />Approve</button><button className="bank-button danger compact" type="button" disabled={busyLoan === row.id} title="Reject" onClick={() => decideLoan(row, 'REJECTED')}><X size={13} />Reject</button></span> }]} rows={reports?.loans || []} empty="There are no loan applications." />
    </section>
    <div className="admin-section-grid workspace-section">
      <section className="panel"><div className="panel-heading"><div><h2>Customers</h2><p>Latest 100 customer profiles.</p></div></div><Table columns={[{ key: 'name', label: 'Name' }, { key: 'email', label: 'Email' }, { key: 'role', label: 'Role' }, { key: 'status', label: 'Status' }]} rows={reports?.customers || []} empty="No customers." /></section>
      <section className="panel"><div className="panel-heading"><div><h2>Accounts</h2><p>Latest 200 accounts.</p></div></div><Table columns={[{ key: 'accountNumber', label: 'Account' }, { key: 'customerName', label: 'Customer' }, { key: 'balance', label: 'Balance', align: 'right', render: row => money(row.balance) }, { key: 'accountStatus', label: 'Status' }]} rows={reports?.accounts || []} empty="No accounts." /></section>
      <section className="panel"><div className="panel-heading"><div><h2>Transfers</h2><p>Latest 100 simulated transfers.</p></div></div><Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'status', label: 'Status' }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }, { key: 'createdAt', label: 'Created', render: row => dateTime(row.createdAt) }]} rows={reports?.transfers || []} empty="No transfers." /></section>
      <section className="panel"><div className="panel-heading"><div><h2>Bill payments</h2><p>Latest 100 simulated payments.</p></div></div><Table columns={[{ key: 'reference', label: 'Reference' }, { key: 'category', label: 'Category' }, { key: 'status', label: 'Status' }, { key: 'amount', label: 'Amount', align: 'right', render: row => money(row.amount) }]} rows={reports?.bills || []} empty="No bill payments." /></section>
      <section className="panel admin-audit-panel"><div className="panel-heading"><div><h2>Audit events</h2><p>Actor, action and time for sensitive operations.</p></div></div><Table columns={[{ key: 'actorEmail', label: 'Actor' }, { key: 'action', label: 'Action' }, { key: 'resourceReference', label: 'Reference' }, { key: 'createdAt', label: 'When', render: row => dateTime(row.createdAt) }]} rows={reports?.audit || []} empty="No audit events." /></section>
    </div>
  </section>
}