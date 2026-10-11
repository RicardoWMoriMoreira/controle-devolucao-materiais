import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { getCurrentUser, login, logout } from './services/auth'
import type { CurrentUser } from './services/auth'
import EventsPanel from './components/EventsPanel'
import MaterialsPanel from './components/MaterialsPanel'
import CoursesPanel from './components/CoursesPanel'
import './App.css'

function App() {
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [checking, setChecking] = useState(true)
  const [busy, setBusy] = useState(false)
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  const handleSessionExpired = useCallback(() => {
    setUser(null)
    setPassword('')
    setError('Sua sessao expirou. Entre novamente.')
  }, [])

  useEffect(() => {
    let active = true

    getCurrentUser()
      .then((currentUser) => {
        if (active) setUser(currentUser)
      })
      .catch(() => {
        if (active) {
          setError('Nao foi possivel conectar ao sistema. Confira se a API esta ligada.')
        }
      })
      .finally(() => {
        if (active) setChecking(false)
      })

    return () => {
      active = false
    }
  }, [])

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return

    setBusy(true)
    setError('')

    try {
      const currentUser = await login(username.trim(), password)
      setUser(currentUser)
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : 'Nao foi possivel entrar no sistema.',
      )
    } finally {
      setPassword('')
      setBusy(false)
    }
  }

  async function handleLogout() {
    if (busy) return

    setBusy(true)
    setError('')

    try {
      await logout()
      setUser(null)
      setPassword('')
    } catch {
      setError('Nao foi possivel sair. Tente novamente.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <section className={user ? "auth-card dashboard-card" : "auth-card"} aria-labelledby="page-title">
        <span className="brand">Controle de materiais</span>
        <h1 id="page-title">Devolucao de materiais</h1>

        {checking ? (
          <p role="status">Verificando sua sessao...</p>
        ) : user ? (
          <>
            <p>Bem-vindo, <strong>{user.username}</strong>.</p>
            <EventsPanel onSessionExpired={handleSessionExpired} />
            <MaterialsPanel onSessionExpired={handleSessionExpired} />
            <CoursesPanel onSessionExpired={handleSessionExpired} />
            {error && <p className="error" role="alert">{error}</p>}
            <button onClick={handleLogout} disabled={busy}>
              {busy ? 'Saindo...' : 'Sair'}
            </button>
          </>
        ) : (
          <>
            <p className="subtitle">Entre com seu usuario e senha.</p>
            <form onSubmit={handleLogin}>
              <label htmlFor="username">Usuario</label>
              <input
                id="username"
                name="username"
                autoComplete="username"
                value={username}
                onChange={(event) => setUsername(event.target.value)}
                required
                disabled={busy}
              />

              <label htmlFor="password">Senha</label>
              <input
                id="password"
                name="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                required
                disabled={busy}
              />

              {error && <p className="error" role="alert">{error}</p>}

              <button type="submit" disabled={busy}>
                {busy ? 'Entrando...' : 'Entrar'}
              </button>
            </form>
          </>
        )}
      </section>
    </main>
  )
}

export default App

