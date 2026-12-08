import { useState } from 'react'
import { ArrowRight, Eye, EyeOff, Fingerprint, LockKeyhole, ShieldCheck, TriangleAlert } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { Button } from '../components/ui/button.jsx'
import ThemeToggle from '../components/ThemeToggle.jsx'
import { useAuth } from '../auth/useAuth.js'
import '../App.css'

function BrandMark() {
  return <span className="brand-mark"><span className="brand-icon"><Fingerprint size={21} strokeWidth={1.7} /></span>BankEase</span>
}

export default function AuthPage({ mode }) {
  const isRegister = mode === 'register'
  const navigate = useNavigate()
  const { authenticate } = useAuth()
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [values, setValues] = useState({ name: '', email: '', phone: '', password: '' })

  function updateField(event) {
    setValues(current => ({ ...current, [event.target.name]: event.target.value }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      const credentials = isRegister ? values : { email: values.email, password: values.password }
      await authenticate(isRegister ? '/api/auth/register' : '/api/auth/login', credentials)
      navigate('/dashboard', { replace: true })
    } catch (requestError) {
      setError(requestError.message || 'We could not complete that request. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-layout">
      <section className="brand-panel" aria-label="BankEase">
        <BrandMark />
        <div className="brand-message">
          <div className="brand-eyebrow">A clearer way to bank</div>
          <h1>Your finances, in good order.</h1>
          <p>One secure place to see your account and keep track of what matters.</p>
        </div>
        <div className="brand-footer">
          <span>BankEase · Secure banking</span>
          <span><ShieldCheck size={14} /> Secure access</span>
        </div>
      </section>

      <section className="auth-main">
        <ThemeToggle className="auth-theme-toggle" />
        <div className="auth-card">
          <div className="mobile-brand"><span className="brand-icon"><Fingerprint size={20} /></span>BankEase</div>
          <header className="form-heading">
            <span className="eyebrow">{isRegister ? 'Get started' : 'Welcome back'}</span>
            <h2>{isRegister ? 'Create your account' : 'Sign in to BankEase'}</h2>
            <p>{isRegister ? 'A few details, then your account is ready.' : 'Enter your details to securely access your account.'}</p>
          </header>

          <form className="auth-form" onSubmit={submit}>
            {isRegister && <div className="field"><label htmlFor="name">Full name</label><input id="name" name="name" autoComplete="name" placeholder="Your name" maxLength={120} required value={values.name} onChange={updateField} /></div>}
            <div className="field"><label htmlFor="email">Email address</label><input id="email" name="email" type="email" autoComplete="email" placeholder="you@example.com" maxLength={254} required value={values.email} onChange={updateField} /></div>
            {isRegister && <div className="field"><label htmlFor="phone">Phone number</label><input id="phone" name="phone" type="tel" autoComplete="tel" placeholder="+1 555 010 2040" maxLength={30} required value={values.phone} onChange={updateField} /></div>}
            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="password-wrap">
                <input id="password" name="password" type={showPassword ? 'text' : 'password'} autoComplete={isRegister ? 'new-password' : 'current-password'} placeholder={isRegister ? 'At least 12 characters' : 'Enter your password'} minLength={isRegister ? 12 : undefined} required value={values.password} onChange={updateField} />
                <button className="password-toggle" type="button" aria-label={showPassword ? 'Hide password' : 'Show password'} onClick={() => setShowPassword(value => !value)}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button>
              </div>
              {isRegister && <p className="form-note">Use 12 or more characters. Your password is stored as a one-way hash.</p>}
            </div>
            {error && <div className="form-error" role="alert"><TriangleAlert size={16} />{error}</div>}
            <Button className="auth-submit" type="submit" disabled={loading}>
              <span>{loading ? 'Please wait...' : isRegister ? 'Create account' : 'Sign in'}</span>
              {!loading && <ArrowRight size={17} />}
            </Button>
          </form>

          <p className="auth-switch">{isRegister ? 'Already have an account?' : 'New to BankEase?'} <Link to={isRegister ? '/login' : '/register'}>{isRegister ? 'Sign in' : 'Create an account'}</Link></p>
          <p className="form-note security-note"><LockKeyhole size={12} /> Never share your sign-in details.</p>
        </div>
      </section>
    </main>
  )
}