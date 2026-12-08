import { useEffect, useState } from 'react'
import { Moon, Sun } from 'lucide-react'

function readTheme() {
  try {
    return localStorage.getItem('bankease-theme') === 'dark' ? 'dark' : 'light'
  } catch {
    return 'light'
  }
}

export default function ThemeToggle({ className = '' }) {
  const [theme, setTheme] = useState(readTheme)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    try {
      localStorage.setItem('bankease-theme', theme)
    } catch {
      return
    }
  }, [theme])

  const label = theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'
  return <button className={`theme-toggle ${className}`} type="button" title={label} aria-label={label} aria-pressed={theme === 'dark'} onClick={() => setTheme(value => value === 'dark' ? 'light' : 'dark')}>
    {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
  </button>
}