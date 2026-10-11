import { getCsrf } from './auth'
import { SessionExpiredError } from './events'

export type MaterialType = 'APOSTILA' | 'KIT_ESTOJO'

export type RegisterMaterialInput = {
  code: string
  description: string
  type: MaterialType
}

export type RegisteredMaterial = RegisterMaterialInput & {
  active: boolean
}

async function checkResponse(response: Response): Promise<void> {
  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.ok) return

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  let message = 'Não foi possível confirmar a operação. Atualize a lista antes de tentar novamente.'

  if (response.status === 400) {
    message = 'Confira o código, a descrição e o tipo do material.'
  } else if (response.status === 404) {
    message = 'Material não encontrado. Atualize a lista.'
  } else if (response.status === 409) {
    message = 'Código já cadastrado ou material já inativo. Atualize a lista.'
  }

  try {
    const problem: unknown = await response.json()

    if (
      typeof problem === 'object' &&
      problem !== null &&
      'detail' in problem &&
      typeof problem.detail === 'string'
    ) {
      message = problem.detail
    }
  } catch {
    // Mantém a mensagem correspondente ao status HTTP.
  }

  throw new Error(message)
}

export async function registerMaterial(
  input: RegisterMaterialInput,
): Promise<RegisteredMaterial> {
  const csrf = await getCsrf()

  const response = await fetch('/api/materials', {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(input),
  })

  await checkResponse(response)
  return response.json()
}

export async function deactivateMaterial(code: string): Promise<void> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/materials/${encodeURIComponent(code)}/deactivate`,
    {
      method: 'POST',
      credentials: 'include',
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  await checkResponse(response)
}

export async function reactivateMaterial(code: string): Promise<void> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/materials/${encodeURIComponent(code)}/reactivate`,
    {
      method: 'POST',
      credentials: 'include',
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  await checkResponse(response)
}
