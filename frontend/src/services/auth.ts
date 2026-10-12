export type CurrentUser = {
  username: string
}

type CsrfToken = {
  headerName: string
  parameterName: string
  token: string
}

export async function getCsrf(): Promise<CsrfToken> {
  const response = await fetch('/api/auth/csrf', {
    credentials: 'include',
    cache: 'no-store',
  })

  if (!response.ok) {
    throw new Error('Nao foi possivel preparar a autenticacao.')
  }

  return response.json()
}

export async function getCurrentUser(): Promise<CurrentUser | null> {
  const controller = new AbortController()
  const timeout = window.setTimeout(() => controller.abort(), 10_000)

  try {
    const response = await fetch('/api/auth/me', {
      credentials: 'include',
      cache: 'no-store',
      signal: controller.signal,
    })

    if (response.status === 401) {
      return null
    }

    if (!response.ok) {
      throw new Error('Não foi possível consultar sua sessão.')
    }

    return await response.json()
  } catch (cause) {
    if (controller.signal.aborted) {
      throw new Error(
        'O sistema não respondeu em 10 segundos. Tente novamente.',
        { cause },
      )
    }

    throw cause
  } finally {
    window.clearTimeout(timeout)
  }
}

export async function login(
  username: string,
  password: string,
): Promise<CurrentUser> {
  const csrf = await getCsrf()

  const response = await fetch('/api/auth/login', {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded',
      [csrf.headerName]: csrf.token,
    },
    body: new URLSearchParams({ username, password }),
  })

  if (response.status === 401) {
    throw new Error('Usuario ou senha invalidos.')
  }

  if (response.status === 403) {
    throw new Error('A verificacao de seguranca falhou. Tente entrar novamente.')
  }

  if (!response.ok) {
    throw new Error('Nao foi possivel entrar no sistema.')
  }

  await getCsrf()

  const user = await getCurrentUser()

  if (user === null) {
    throw new Error('A sessao nao foi mantida. Tente entrar novamente.')
  }

  return user
}

export async function logout(): Promise<void> {
  const csrf = await getCsrf()

  const response = await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
    headers: {
      [csrf.headerName]: csrf.token,
    },
  })

  if (!response.ok) {
    throw new Error('Nao foi possivel encerrar a sessao.')
  }
}
