import { getCsrf } from './auth'
import { SessionExpiredError } from './events'
import type { CourseEvent } from './events'

async function changeReturn(
  number: string,
  reopen: boolean,
): Promise<CourseEvent> {
  const csrf = await getCsrf()
  const suffix = reopen ? '/return/reopen' : '/return'

  const response = await fetch(
    `/api/events/${encodeURIComponent(number)}${suffix}`,
    {
      method: 'POST',
      credentials: 'include',
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificacao de seguranca falhou. Atualize a pagina.')
  }

  if (response.status === 404) {
    throw new Error('Evento nao encontrado. Atualize a lista.')
  }

  if (response.status === 409) {
    throw new Error(
      'O estado do evento mudou ou nao permite esta operacao. Atualize a lista.',
    )
  }

  if (!response.ok) {
    throw new Error(
      'Nao foi possivel concluir a operacao. Consulte o evento antes de tentar novamente.',
    )
  }

  return response.json()
}

export function confirmReturn(number: string): Promise<CourseEvent> {
  return changeReturn(number, false)
}

export function reopenReturn(number: string): Promise<CourseEvent> {
  return changeReturn(number, true)
}
