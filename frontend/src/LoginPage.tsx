import { useState } from 'react'
import { Link } from 'react-router'
import { login } from './auth'
import type { User } from './types'

// the login page, a visitor comes here from the log in button in the top bar
export default function LoginPage({ onLoggedIn }: { onLoggedIn: (user: User) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)

  const submit = () => {
    setError(null)
    login(username, password)
      .then(onLoggedIn)
      .catch((err: Error) => setError(err.message))
  }

  return (
    <div className="login-page">
      <form
        className="login-box"
        onSubmit={(e) => {
          // stops the browser from reloading the page, react handles the form instead
          e.preventDefault()
          submit()
        }}
      >
        <h1>Pour &amp; Plate</h1>
        <p className="login-tagline">Food, friends and hidden gems</p>

        <label>
          Username
          <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" />
        </label>

        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
          />
        </label>

        <button type="submit">Log in</button>

        {error && <p className="error">{error}</p>}

        {/* a visitor can go back and keep looking around without an account */}
        <Link to="/" className="login-back">
          ← Back to Pour &amp; Plate
        </Link>
      </form>
    </div>
  )
}