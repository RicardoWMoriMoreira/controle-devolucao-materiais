import { getCsrf } from './auth'
import { SessionExpiredError } from './events'
import type { CourseEvent } from './events'

export type RegisterEventInput = {
  number: string
  courseId: string
  items: {
    materialCode: string
    receivedQuantity: number
    distributedQuantity: number
  }[]
}

async function validationMessage(response: Response): Promise<string> {
  const fallback = 'Confira o numero, o curso e as quantidades informadas.'

  try {
    const problem: unknown = await response.json()

    if (
      typeof problem === 'object' &&
      problem !== null &&
      'detail' in problem &&
      typeof problem.detail === 'string'
    ) {
      return problem.detail
    }
  } catch {
    return fallback
  }

  return fallback
}

export async function registerEvent(
  input: RegisterEventInput,
): Promise<CourseEvent> {
  const csrf = await getCsrf()

  const response = await fetch('/api/events', {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(input),
  })

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificacao de seguranca falhou. Atualize a pagina.')
  }

  if (response.status === 409) {
    throw new Error('Ja existe um evento com este numero.')
  }

  if (response.status === 400) {
    throw new Error(await validationMessage(response))
  }

  if (!response.ok) {
    throw new Error(
      'Nao foi possivel confirmar o cadastro. Consulte o numero do evento antes de tentar novamente.',
    )
  }

  return response.json()
}
