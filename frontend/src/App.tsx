import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { getCurrentUser, login, logout } from './services/auth'
import type { CurrentUser } from './services/auth'
import EventsPanel from './components/EventsPanel'
import MaterialsPanel from './components/MaterialsPanel'
import CoursesPanel from './components/CoursesPanel'
import './App.css'

type Section = 'events' | 'materials' | 'courses'

function App() {
  const [section, setSection] = useState<Section>('events')
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [checking, setChecking] = useState(true)
  const [sessionError, setSessionError] = useState('')
  const [sessionAttempt, setSessionAttempt] = useState(0)
  const [busy, setBusy] = useState(false)
  const [operationBusy, setOperationBusy] = useState(false)
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  const handleSessionExpired = useCallback(() => {
    setOperationBusy(false)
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
      .catch((cause: unknown) => {
        if (active) {
          setSessionError(
            cause instanceof Error && cause.name !== 'TypeError'
              ? cause.message
              : 'Não foi possível conectar ao sistema. Confira se a API está ligada.',
          )
        }
      })
      .finally(() => {
        if (active) setChecking(false)
      })

    return () => {
      active = false
    }
  }, [sessionAttempt])

  function retrySession() {
    setSessionError('')
    setChecking(true)
    setSessionAttempt((current) => current + 1)
  }

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return

    setBusy(true)
    setError('')

    try {
      const currentUser = await login(username.trim(), password)
      setSection('events')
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
    if (busy || operationBusy) return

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
          <p role="status">Verificando sua sessão...</p>
        ) : sessionError ? (
          <>
            <p className="error" role="alert">{sessionError}</p>
            <button type="button" onClick={retrySession}>
              Tentar novamente
            </button>
          </>
        ) : user ? (
          <>
            <div className="dashboard-header">
              <p>Bem-vindo, <strong>{user.username}</strong>.</p>
              <button
                type="button"
                className="logout-button"
                onClick={handleLogout}
                disabled={busy || operationBusy}
              >
                {busy ? 'Saindo...' : 'Sair'}
              </button>
            </div>

            <nav className="dashboard-nav" aria-label="Seções do sistema">
              <button
                type="button"
                aria-pressed={section === 'events'}
                onClick={() => setSection('events')}
                disabled={busy || operationBusy}
              >
                Eventos
              </button>
              <button
                type="button"
                aria-pressed={section === 'materials'}
                onClick={() => setSection('materials')}
                disabled={busy || operationBusy}
              >
                Materiais
              </button>
              <button
                type="button"
                aria-pressed={section === 'courses'}
                onClick={() => setSection('courses')}
                disabled={busy || operationBusy}
              >
                Cursos
              </button>
            </nav>

            <p className="navigation-hint">
              {operationBusy
                ? 'Aguarde a operação terminar para navegar ou sair.'
                : 'Salve ou cancele suas alterações antes de trocar de seção.'}
            </p>

            {error && <p className="error" role="alert">{error}</p>}

            {section === 'events' && (
              <EventsPanel
                onSessionExpired={handleSessionExpired}
                onBusyChange={setOperationBusy}
              />
            )}
            {section === 'materials' && (
              <MaterialsPanel
                onSessionExpired={handleSessionExpired}
                onBusyChange={setOperationBusy}
              />
            )}
            {section === 'courses' && (
              <CoursesPanel
                onSessionExpired={handleSessionExpired}
                onBusyChange={setOperationBusy}
              />
            )}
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
                disabled={busy || operationBusy}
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
                disabled={busy || operationBusy}
              />

              {error && <p className="error" role="alert">{error}</p>}

              <button type="submit" disabled={busy || operationBusy}>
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
