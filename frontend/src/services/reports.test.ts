import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { SessionExpiredError } from './events'
import { downloadEventReport } from './reports'

const fetchMock = vi.fn<typeof fetch>()
const createObjectURL = vi.fn<(blob: Blob) => string>()
const revokeObjectURL = vi.fn<(url: string) => void>()
const OriginalURL = URL

let downloaded: {
  href: string
  filename: string
  connected: boolean
} | undefined

beforeEach(() => {
  fetchMock.mockReset()
  createObjectURL.mockReset().mockReturnValue('blob:relatorio-teste')
  revokeObjectURL.mockReset()
  downloaded = undefined

  vi.useFakeTimers()
  vi.stubGlobal('fetch', fetchMock)

  class TestURL extends OriginalURL {
    static createObjectURL = createObjectURL
    static revokeObjectURL = revokeObjectURL
  }

  vi.stubGlobal('URL', TestURL)

  vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(
    function (this: HTMLAnchorElement) {
      downloaded = {
        href: this.href,
        filename: this.download,
        connected: this.isConnected,
      }
    },
  )
})

afterEach(() => {
  vi.clearAllTimers()
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

function pdfResponse() {
  return new Response('%PDF-1.7\nPDF simulado', {
    status: 200,
    headers: { 'Content-Type': 'application/pdf' },
  })
}

describe('downloadEventReport', () => {
  it('combina os filtros e libera a URL temporária após o download', async () => {
    fetchMock.mockResolvedValueOnce(pdfResponse())

    await downloadEventReport('NAO_ENTREGUE', ' EVT/001 & A ')

    const request = fetchMock.mock.calls[0]
    const address = new OriginalURL(String(request?.[0]), 'http://localhost')

    expect(address.pathname).toBe('/api/reports/events')
    expect(address.searchParams.get('status')).toBe('NAO_ENTREGUE')
    expect(address.searchParams.get('numberSearch')).toBe('EVT/001 & A')
    expect([...address.searchParams.keys()]).toHaveLength(2)
    expect(request?.[1]).toEqual({
      credentials: 'include',
      cache: 'no-store',
      headers: { Accept: 'application/pdf' },
    })

    expect(createObjectURL).toHaveBeenCalledTimes(1)
    expect(createObjectURL.mock.calls[0]?.[0].size).toBeGreaterThan(0)
    expect(downloaded).toEqual({
      href: 'blob:relatorio-teste',
      filename: 'devolucao-NAO_ENTREGUE-pesquisa.pdf',
      connected: true,
    })
    expect(document.querySelector('a[download]')).not.toBeInTheDocument()

    await vi.advanceTimersByTimeAsync(999)
    expect(revokeObjectURL).not.toHaveBeenCalled()

    await vi.advanceTimersByTimeAsync(1)
    expect(revokeObjectURL).toHaveBeenCalledExactlyOnceWith(
      'blob:relatorio-teste',
    )
  })

  it('omite os filtros quando o status e a pesquisa estão vazios', async () => {
    fetchMock.mockResolvedValueOnce(pdfResponse())

    await downloadEventReport('', '   ')

    expect(fetchMock).toHaveBeenCalledExactlyOnceWith(
      '/api/reports/events',
      expect.any(Object),
    )
    expect(downloaded?.filename).toBe('devolucao-TODOS.pdf')
  })

  it('informa sessão expirada para HTTP 401 e não inicia o download', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 401 }))

    await expect(downloadEventReport('')).rejects.toBeInstanceOf(
      SessionExpiredError,
    )

    expect(createObjectURL).not.toHaveBeenCalled()
    expect(downloaded).toBeUndefined()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('informa falha de geração para erro HTTP e não inicia o download', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 500 }))

    await expect(downloadEventReport('ENTREGUE')).rejects.toThrow(
      'Nao foi possivel gerar o relatorio. Tente novamente.',
    )

    expect(createObjectURL).not.toHaveBeenCalled()
    expect(downloaded).toBeUndefined()
  })

  it('recusa uma resposta bem-sucedida que não contém PDF', async () => {
    fetchMock.mockResolvedValueOnce(new Response('<html>Resposta inesperada</html>', {
      status: 200,
      headers: { 'Content-Type': 'text/html' },
    }))

    await expect(downloadEventReport('')).rejects.toThrow(
      'O sistema retornou um formato inesperado.',
    )

    expect(createObjectURL).not.toHaveBeenCalled()
    expect(downloaded).toBeUndefined()
  })
})
