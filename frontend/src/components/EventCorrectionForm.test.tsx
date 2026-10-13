import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { CourseEvent } from '../services/events'
import { correctEventQuantities } from '../services/eventCorrections'
import EventCorrectionForm from './EventCorrectionForm'

vi.mock('../services/eventCorrections', () => ({
  correctEventQuantities: vi.fn(),
}))

const event: CourseEvent = {
  number: '267776',
  courseId: 'a8fce5e3-8df5-4ee0-915d-22aca4c6c613',
  returnStatus: 'NAO_ENTREGUE',
  items: [{
    materialCode: 'PR.0354',
    receivedQuantity: 20,
    distributedQuantity: 15,
    returnQuantity: 5,
  }],
}

function renderForm() {
  const callbacks = {
    onSaved: vi.fn(),
    onCancel: vi.fn(),
    onSessionExpired: vi.fn(),
    onBusyChange: vi.fn(),
    onDirtyChange: vi.fn(),
  }

  render(
    <EventCorrectionForm
      event={event}
      materialCode="PR.0354"
      materialDescription="Apostila de combate a incendio"
      {...callbacks}
    />,
  )

  return {
    ...callbacks,
    user: userEvent.setup(),
    received: screen.getByRole('spinbutton', { name: 'Recebido' }),
    distributed: screen.getByRole('spinbutton', {
      name: 'Entregue aos alunos',
    }),
  }
}

describe('EventCorrectionForm — alterações não salvas', () => {
  it('preserva os valores quando o usuário recusa o descarte', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = renderForm()

    await form.user.clear(form.received)
    await form.user.type(form.received, '21')
    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(form.onCancel).not.toHaveBeenCalled()
    expect(form.received).toHaveValue(21)
    expect(form.distributed).toHaveValue(15)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(correctEventQuantities).not.toHaveBeenCalled()
  })

  it('solicita o fechamento quando o usuário confirma o descarte', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    const form = renderForm()

    await form.user.clear(form.distributed)
    await form.user.type(form.distributed, '16')
    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(form.onCancel).toHaveBeenCalledTimes(1)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)
    expect(correctEventQuantities).not.toHaveBeenCalled()
  })

  it('permite fechar sem confirmação após restaurar os valores originais', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = renderForm()

    await form.user.clear(form.received)
    await form.user.type(form.received, '21')
    await form.user.clear(form.distributed)
    await form.user.type(form.distributed, '16')

    await form.user.clear(form.received)
    await form.user.type(form.received, '20')
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)

    await form.user.clear(form.distributed)
    await form.user.type(form.distributed, '15')
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)

    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).not.toHaveBeenCalled()
    expect(form.onCancel).toHaveBeenCalledTimes(1)
    expect(correctEventQuantities).not.toHaveBeenCalled()
  })

  it('mantém o preenchimento e libera os controles quando a gravação falha', async () => {
    vi.mocked(correctEventQuantities).mockRejectedValueOnce(
      new Error('A situação do evento mudou. Consulte novamente.'),
    )
    const form = renderForm()

    await form.user.clear(form.received)
    await form.user.type(form.received, '21')
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar correção' }),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'A situação do evento mudou. Consulte novamente.',
    )
    expect(correctEventQuantities).toHaveBeenCalledExactlyOnceWith(
      '267776',
      'PR.0354',
      {
        receivedQuantity: 21,
        distributedQuantity: 15,
        expectedReceivedQuantity: 20,
        expectedDistributedQuantity: 15,
      },
    )
    expect(form.received).toHaveValue(21)
    expect(form.distributed).toHaveValue(15)
    expect(form.received).toBeEnabled()
    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeEnabled()
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onCancel).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(form.onBusyChange).toHaveBeenCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)
  })
})

describe('EventCorrectionForm — quantidades originais', () => {
  it('envia os valores da abertura ao salvar as novas quantidades', async () => {
    const updated: CourseEvent = {
      ...event,
      items: [{
        materialCode: 'PR.0354',
        receivedQuantity: 22,
        distributedQuantity: 16,
        returnQuantity: 6,
      }],
    }
    vi.mocked(correctEventQuantities).mockResolvedValueOnce(updated)
    const form = renderForm()

    await form.user.clear(form.received)
    await form.user.type(form.received, '22')
    await form.user.clear(form.distributed)
    await form.user.type(form.distributed, '16')
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar correção' }),
    )

    expect(correctEventQuantities).toHaveBeenCalledExactlyOnceWith(
      '267776',
      'PR.0354',
      {
        receivedQuantity: 22,
        distributedQuantity: 16,
        expectedReceivedQuantity: 20,
        expectedDistributedQuantity: 15,
      },
    )
    expect(form.onSaved).toHaveBeenCalledExactlyOnceWith(updated)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)
  })

  it('mantém os valores originais e o rascunho após conflito e nova tentativa', async () => {
    vi.mocked(correctEventQuantities).mockRejectedValue(
      new Error('O evento mudou ou não permite correção. Atualize a lista.'),
    )
    const form = renderForm()

    await form.user.clear(form.received)
    await form.user.type(form.received, '22')
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar correção' }),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'O evento mudou ou não permite correção.',
    )
    expect(form.received).toHaveValue(22)
    expect(form.distributed).toHaveValue(15)
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)

    await form.user.clear(form.distributed)
    await form.user.type(form.distributed, '16')
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar correção' }),
    )

    expect(correctEventQuantities).toHaveBeenCalledTimes(2)
    expect(correctEventQuantities).toHaveBeenNthCalledWith(
      2,
      '267776',
      'PR.0354',
      {
        receivedQuantity: 22,
        distributedQuantity: 16,
        expectedReceivedQuantity: 20,
        expectedDistributedQuantity: 15,
      },
    )
    expect(form.received).toHaveValue(22)
    expect(form.distributed).toHaveValue(16)
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)
  })
})
