import { SessionExpiredError } from './events'
import type { ReturnStatus } from './events'

export async function downloadEventReport(
  status: ReturnStatus | '',
  numberSearch = '',
): Promise<void> {
  const parameters = new URLSearchParams()

  if (status) parameters.set('status', status)

  const searchedNumber = numberSearch.trim()
  if (searchedNumber) parameters.set('numberSearch', searchedNumber)

  const query = parameters.size > 0 ? `?${parameters.toString()}` : ''

  const response = await fetch(`/api/reports/events${query}`, {
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/pdf',
    },
  })

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (!response.ok) {
    throw new Error('Nao foi possivel gerar o relatorio. Tente novamente.')
  }

  if (!response.headers.get('Content-Type')?.includes('application/pdf')) {
    throw new Error('O sistema retornou um formato inesperado.')
  }

  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')

  link.href = url
  link.download = `devolucao-${status || 'TODOS'}${searchedNumber ? '-pesquisa' : ''}.pdf`
  document.body.appendChild(link)

  try {
    link.click()
  } finally {
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
}
