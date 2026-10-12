import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { getCurrentUser } from './auth'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  vi.useFakeTimers()
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

describe('getCurrentUser — consulta de sessão', () => {
  it('retorna o usuário e cancela o temporizador após resposta válida', async () => {
    fetchMock.mockResolvedValueOnce(new Response(
      JSON.stringify({ username: 'ricardo' }),
      {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      },
    ))

    await expect(getCurrentUser()).resolves.toEqual({
      username: 'ricardo',
    })

    expect(fetchMock).toHaveBeenCalledExactlyOnceWith(
      '/api/auth/me',
      expect.objectContaining({
        credentials: 'include',
        cache: 'no-store',
        signal: expect.any(AbortSignal),
      }),
    )
    expect(vi.getTimerCount()).toBe(0)

    await vi.advanceTimersByTimeAsync(10_000)

    const options = fetchMock.mock.calls[0]?.[1]
    expect(options?.signal?.aborted).toBe(false)
  })

  it('retorna null para HTTP 401 e limpa o temporizador', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 401 }))

    await expect(getCurrentUser()).resolves.toBeNull()

    expect(vi.getTimerCount()).toBe(0)
  })

  it('informa falha de consulta para erro HTTP, sem tratar como sessão ausente', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 500 }))

    await expect(getCurrentUser()).rejects.toThrow(
      'Não foi possível consultar sua sessão.',
    )

    expect(vi.getTimerCount()).toBe(0)
  })

  it('preserva o erro de rede original e limpa o temporizador', async () => {
    const cause = new TypeError('Failed to fetch')
    fetchMock.mockRejectedValueOnce(cause)

    await expect(getCurrentUser()).rejects.toBe(cause)

    expect(vi.getTimerCount()).toBe(0)
  })

  it('aborta a consulta aos dez segundos e preserva a causa do erro', async () => {
    const cause = new DOMException('Consulta interrompida', 'AbortError')

    fetchMock.mockImplementationOnce((_input, options) => {
      const signal = options?.signal
      if (!signal) throw new Error('A consulta deve informar um sinal de cancelamento.')

      return new Promise<Response>((_resolve, reject) => {
        signal.addEventListener('abort', () => reject(cause), { once: true })
      })
    })

    const request = getCurrentUser()

    // Conecta a verificação antes de provocar a rejeição da consulta.
    const rejection = expect(request).rejects.toMatchObject({
      message: 'O sistema não respondeu em 10 segundos. Tente novamente.',
      cause,
    })

    const options = fetchMock.mock.calls[0]?.[1]

    await vi.advanceTimersByTimeAsync(9_999)
    expect(options?.signal?.aborted).toBe(false)

    await vi.advanceTimersByTimeAsync(1)
    await rejection

    expect(options?.signal?.aborted).toBe(true)
    expect(fetchMock).toHaveBeenCalledTimes(1)
    expect(vi.getTimerCount()).toBe(0)
  })
})
