import { getCsrf } from './auth'

export type PendingMaterial = {
  materialCode: string
  description: string
  quantity: number
}

export type AssistantReply = {
  supported: boolean
  message: string
  data: {
    generatedAt: string
    numberSearch: string
    pendingEventCount: number
    events: {
      eventNumber: string
      courseName: string
      items: PendingMaterial[]
    }[]
    materialTotals: PendingMaterial[]
  } | null
}

export class AssistantSessionExpiredError extends Error {
  constructor() {
    super('Sua sessão expirou. Entre novamente.')
    this.name = 'AssistantSessionExpiredError'
  }
}

export async function askAssistant(
  question: string,
): Promise<AssistantReply> {
  const text = question.trim()

  if (!text || text.length > 1000) {
    throw new Error('Informe uma pergunta de até 1000 caracteres.')
  }

  const csrf = await getCsrf()
  const controller = new AbortController()
  const timeout = window.setTimeout(() => controller.abort(), 55_000)

  try {
    const response = await fetch('/api/assistant/ask', {
      method: 'POST',
      credentials: 'include',
      cache: 'no-store',
      signal: controller.signal,
      headers: {
        'Content-Type': 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify({ question: text }),
    })

    if (response.status === 401) {
      throw new AssistantSessionExpiredError()
    }

    if (response.status === 403) {
      throw new Error(
        'A verificação de segurança falhou. Atualize a página e tente novamente.',
      )
    }

    if (response.status === 503) {
      throw new Error(
        'O assistente está indisponível. Confira se o Ollama está aberto e tente novamente.',
      )
    }

    if (!response.ok) {
      throw new Error('Não foi possível consultar o assistente.')
    }

    return await response.json()
  } catch (cause) {
    if (controller.signal.aborted) {
      throw new Error(
        'A consulta demorou mais de 55 segundos. Aguarde um pouco antes de tentar novamente.',
        { cause },
      )
    }

    throw cause
  } finally {
    window.clearTimeout(timeout)
  }
}
