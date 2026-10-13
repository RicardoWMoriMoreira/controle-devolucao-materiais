import { getCsrf } from './auth'
import { SessionExpiredError } from './events'
import type { CourseEvent } from './events'

export type CorrectQuantitiesInput = {
  receivedQuantity: number
  distributedQuantity: number
  expectedReceivedQuantity: number
  expectedDistributedQuantity: number
}

async function validationMessage(response: Response): Promise<string> {
  const fallback = 'Confira as quantidades informadas.'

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

export async function correctEventQuantities(
  number: string,
  materialCode: string,
  input: CorrectQuantitiesInput,
): Promise<CourseEvent> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/events/${encodeURIComponent(number)}/items/${encodeURIComponent(materialCode)}/quantities`,
    {
      method: 'PATCH',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify(input),
    },
  )

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  if (response.status === 404) {
    throw new Error('Evento ou material não encontrado. Atualize a lista.')
  }

  if (response.status === 409) {
    throw new Error(
      'O evento mudou ou não permite correção. Atualize a lista. Se estiver entregue, reabra a devolução.',
    )
  }

  if (response.status === 400) {
    throw new Error(await validationMessage(response))
  }

  if (!response.ok) {
    throw new Error(
      'Não foi possível confirmar a correção. Consulte o evento antes de tentar novamente.',
    )
  }

  return response.json()
}
