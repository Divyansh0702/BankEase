import { useState } from 'react'
import { KeyRound, ShieldCheck } from 'lucide-react'
import { useAuth } from '../auth/useAuth.js'
import { apiRequest } from '../api/client.js'
import { useApiData } from '../api/useApiData.js'
import { FormField, LoadingState, Notice, PageHeading } from '../components/Common.jsx'
import '../components/Banking.css'

export default function ProfilePage() {
  const { token } = useAuth()
  const { data: profile, loading, error } = useApiData('/api/customers/me', token)
  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' })
  const [otpCode, setOtpCode] = useState('')
  const [otpInput, setOtpInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const [verified, setVerified] = useState(false)

  async function changePassword(event) {
    event.preventDefault(); setBusy(true); setNotice(null)
    try {
      const result = await apiRequest('/api/customers/me/password', { token, method: 'PUT', body: JSON.stringify(passwords) })
      setPasswords({ currentPassword: '', newPassword: '' }); setNotice({ kind: 'success', text: `${result.message} Your current session remains active until you sign out or the JWT expires.` })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  async function requestOtp() {
    setBusy(true); setNotice(null); setVerified(false)
    try {
      const result = await apiRequest('/api/security/otp', { token, method: 'POST' })
      setOtpCode(result.verificationCode)
      setNotice({ kind: 'warning', text: result.notice })
    } catch (requestError) { setNotice({ kind: 'error', text: `${requestError.message} Enable the Spring dev profile for this simulation.` }) }
    finally { setBusy(false) }
  }

  async function verifyOtp(event) {
    event.preventDefault(); setBusy(true); setNotice(null)
    try {
      const result = await apiRequest('/api/security/otp/verify', { token, method: 'POST', body: JSON.stringify({ code: otpInput }) })
      setVerified(result.verified); setNotice({ kind: result.verified ? 'success' : 'error', text: result.verified ? 'Development OTP verified. No external service was involved.' : 'That code is invalid or expired.' })
    } catch (requestError) { setNotice({ kind: 'error', text: requestError.message }) }
    finally { setBusy(false) }
  }

  if (loading) return <section className="workspace-page"><LoadingState>Loading profile...</LoadingState></section>
  return <section className="workspace-page">
    <PageHeading eyebrow="Your profile" title="Profile & security" subtitle="Manage your customer details and sign-in security." />
    <Notice>{error || (notice?.kind === 'error' ? notice.text : '')}</Notice><Notice kind={notice?.kind || 'success'}>{notice && notice.kind !== 'error' ? notice.text : ''}</Notice>
    <div className="two-column-layout">
      <section className="panel">
        <div className="panel-heading"><div><h2>Customer profile</h2><p>Read-only profile details linked to your authenticated session.</p></div><span className="summary-icon"><ShieldCheck size={17} /></span></div>
        {profile && <dl className="confirm-list"><div><dt>Name</dt><dd>{profile.name}</dd></div><div><dt>Email</dt><dd>{profile.email}</dd></div><div><dt>Phone</dt><dd>{profile.phone}</dd></div><div><dt>Role</dt><dd>{profile.role}</dd></div><div><dt>Account status</dt><dd>{profile.status}</dd></div></dl>}
      </section>
      <section className="panel">
        <div className="panel-heading"><div><h2>Change password</h2><p>Use at least 12 characters. Your current password is required.</p></div><span className="summary-icon"><KeyRound size={17} /></span></div>
        <form className="workspace-form form-plain" onSubmit={changePassword}><div className="form-grid">
          <FormField label="Current password" htmlFor="current-password"><input id="current-password" type="password" autoComplete="current-password" value={passwords.currentPassword} onChange={event => setPasswords({ ...passwords, currentPassword: event.target.value })} required /></FormField>
          <FormField label="New password" htmlFor="new-password"><input id="new-password" type="password" minLength="12" maxLength="72" autoComplete="new-password" value={passwords.newPassword} onChange={event => setPasswords({ ...passwords, newPassword: event.target.value })} required /></FormField>
        </div><button className="bank-button" disabled={busy}>{busy ? 'Updating...' : 'Update password'}</button></form>
      </section>
    </div>
    <section className="workspace-section panel otp-panel">
      <div className="panel-heading"><div><h2>OTP verification simulation</h2><p>This feature works only with the backend dev profile. Codes are not sent by email or SMS.</p></div><span className="summary-icon"><ShieldCheck size={17} /></span></div>
      <div className="form-actions"><button className="bank-button secondary" type="button" disabled={busy} onClick={requestOtp}>Generate development code</button>{otpCode && <div className="otp-code"><small>DEVELOPMENT SIMULATION ONLY</small><strong>{otpCode}</strong></div>}</div>
      {otpCode && <form className="inline-form otp-verify-form" onSubmit={verifyOtp}><FormField label="Enter the six-digit code" htmlFor="otp-input"><input id="otp-input" inputMode="numeric" pattern="[0-9]{6}" maxLength="6" value={otpInput} onChange={event => setOtpInput(event.target.value)} required /></FormField><button className="bank-button" disabled={busy}>{busy ? 'Verifying...' : 'Verify code'}</button>{verified && <span className="status-pill">Verified</span>}</form>}
    </section>
  </section>
}