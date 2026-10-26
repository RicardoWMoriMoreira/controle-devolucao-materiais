import { beforeEach, describe, expect, it, vi } from 'vitest'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import AssistantPanel from './AssistantPanel'
import {
  askAssistant,
  AssistantSessionExpiredError,
} from '../services/assistant'

vi.mock('../services/assistant', async (importOriginal) => {
  const original = await importOriginal<
    typeof import('../services/assistant')
  >()
  return { ...original, askAssistant: vi.fn() }
})

const ask = vi.mocked(askAssistant)

function setup() {
  const onSessionExpired = vi.fn()
  const onBusyChange = vi.fn()

  render(
    <AssistantPanel
      onSessionExpired={onSessionExpired}
      onBusyChange={onBusyChange}
    />,
  )

  fireEvent.change(screen.getByLabelText('Sua pergunta'), {
    target: { value: 'Quais pendências existem?' },
  })
  fireEvent.click(
    screen.getByRole('button', { name: 'Consultar pendências' }),
  )

  return { onSessionExpired, onBusyChange }
}

describe('AssistantPanel', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('mostra os totais e sinaliza o andamento da consulta', async () => {
    ask.mockResolvedValue({
      supported: true,
      message: 'Um evento pendente.',
      data: {
        generatedAt: '2026-10-26T18:00:00Z',
        numberSearch: '',
        pendingEventCount: 1,
        events: [],
        materialTotals: [
          {
            materialCode: 'MA.0037',
            description: 'Estojo Participante',
            quantity: 2,
          },
        ],
      },
    })

    const { onBusyChange } = setup()

    expect(screen.getByRole('button', { name: 'Consultando...' }))
      .toBeDisabled()
    expect(await screen.findByText('Estojo Participante')).toBeVisible()
    expect(screen.getByRole('cell', { name: '2' })).toBeVisible()
    expect(ask).toHaveBeenCalledExactlyOnceWith(
      'Quais pendências existem?',
    )

    await waitFor(() => {
      expect(onBusyChange).toHaveBeenLastCalledWith(false)
    })
    expect(onBusyChange).toHaveBeenNthCalledWith(1, true)
  })

  it('mostra a recusa sem apresentar tabelas', async () => {
    ask.mockResolvedValue({
      supported: false,
      message: 'Não altero cadastros.',
      data: null,
    })

    setup()

    expect(await screen.findByText('Não altero cadastros.')).toBeVisible()
    expect(screen.queryByRole('table')).not.toBeInTheDocument()
  })

  it('mostra o erro e libera uma nova tentativa', async () => {
    ask.mockRejectedValue(new Error('Assistente indisponível.'))

    const { onBusyChange } = setup()

    expect(await screen.findByRole('alert'))
      .toHaveTextContent('Assistente indisponível.')
    expect(screen.getByLabelText('Sua pergunta'))
      .toHaveValue('Quais pendências existem?')

    await waitFor(() => {
      expect(screen.getByRole('button', {
        name: 'Consultar pendências',
      })).toBeEnabled()
      expect(onBusyChange).toHaveBeenLastCalledWith(false)
    })
  })

  it('avisa a aplicação quando a sessão expira', async () => {
    ask.mockRejectedValue(new AssistantSessionExpiredError())

    const { onSessionExpired, onBusyChange } = setup()

    await waitFor(() => {
      expect(onSessionExpired).toHaveBeenCalledTimes(1)
      expect(onBusyChange).toHaveBeenLastCalledWith(false)
    })

    expect(screen.queryByRole('table')).not.toBeInTheDocument()
  })
})
