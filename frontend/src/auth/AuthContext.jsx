import { useEffect, useState } from 'react'
import { apiRequest } from '../api/client.js'
import { AuthContext } from './context.js'

function readStoredCustomer() {
  try {
    return JSON.parse(sessionStorage.getItem('bankease-customer'))
  } catch {
    sessionStorage.removeItem('bankease-customer')
    return null
  }
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => sessionStorage.getItem('bankease-token'))
  const [customer, setCustomer] = useState(readStoredCustomer)

  useEffect(() => {
    function expireSession() {
      sessionStorage.removeItem('bankease-token')
      sessionStorage.removeItem('bankease-customer')
      setToken(null)
      setCustomer(null)
    }
    window.addEventListener('bankease:unauthorized', expireSession)
    return () => window.removeEventListener('bankease:unauthorized', expireSession)
  }, [])

  async function authenticate(path, values) {
    const result = await apiRequest(path, { method: 'POST', body: JSON.stringify(values) })
    sessionStorage.setItem('bankease-token', result.token)
    sessionStorage.setItem('bankease-customer', JSON.stringify(result.customer))
    setToken(result.token)
    setCustomer(result.customer)
    return result
  }

  function logout() {
    sessionStorage.removeItem('bankease-token')
    sessionStorage.removeItem('bankease-customer')
    setToken(null)
    setCustomer(null)
  }

  return <AuthContext.Provider value={{ token, customer, authenticate, logout }}>{children}</AuthContext.Provider>
}
