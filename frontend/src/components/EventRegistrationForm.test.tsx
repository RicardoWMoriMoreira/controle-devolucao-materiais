import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Course, CourseEvent, Material } from '../services/events'
import { listMaterials } from '../services/events'
import { registerEvent } from '../services/eventRegistration'
import EventRegistrationForm from './EventRegistrationForm'

vi.mock('../services/eventRegistration', () => ({
  registerEvent: vi.fn(),
}))

vi.mock('../services/events', async (importOriginal) => {
  const original = await importOriginal<typeof import('../services/events')>()

  return { ...original, listMaterials: vi.fn() }
})

const courses: Course[] = [
  {
    id: 'course-a',
    name: 'Curso com apostila',
    materialCodes: ['PR.0354'],
    active: true,
  },
  {
    id: 'course-b',
    name: 'Curso com kit',
    materialCodes: ['MA.0037'],
    active: true,
  },
  {
    id: 'course-inactive',
    name: 'Curso inativo',
    materialCodes: ['SN.0201'],
    active: false,
  },
]

const materials: Material[] = [
  {
    code: 'PR.0354',
    description: 'Apostila de combate a incendio',
    type: 'APOSTILA',
    active: true,
  },
  {
    code: 'MA.0037',
    description: 'Kit estojo',
    type: 'KIT_ESTOJO',
    active: true,
  },
  {
    code: 'SN.0201',
    description: 'Apostila de primeiros socorros',
    type: 'APOSTILA',
    active: true,
  },
]

const registered: CourseEvent = {
  number: 'EVT-001',
  courseId: 'course-a',
  returnStatus: 'NAO_ENTREGUE',
  items: [{
    materialCode: 'PR.0354',
    receivedQuantity: 20,
    distributedQuantity: 15,
    returnQuantity: 5,
  }],
}

beforeEach(() => {
  vi.mocked(listMaterials).mockResolvedValue(materials)
  vi.mocked(registerEvent).mockReset()
})

async function renderForm() {
  const callbacks = {
    onRegistered: vi.fn(),
    onSessionExpired: vi.fn(),
    onBusyChange: vi.fn(),
    onDirtyChange: vi.fn(),
  }

  render(<EventRegistrationForm courses={courses} {...callbacks} />)

  await waitFor(() => {
    expect(screen.queryByText(
      'Carregando nomes dos materiais...',
    )).not.toBeInTheDocument()
  })

  return {
    ...callbacks,
    user: userEvent.setup(),
    number: screen.getByRole('textbox', { name: 'Numero do evento' }),
    course: screen.getByRole('combobox', { name: 'Curso' }),
  }
}

async function fillDraft(distributed = '15') {
  const form = await renderForm()

  await form.user.type(form.number, ' EVT-001 ')
  await form.user.selectOptions(form.course, 'course-a')

  const receivedInput = screen.getByRole('spinbutton', {
    name: 'Quantidade recebida de Apostila de combate a incendio',
  })
  const distributedInput = screen.getByRole('spinbutton', {
    name: 'Quantidade entregue aos alunos de Apostila de combate a incendio',
  })

  await form.user.type(receivedInput, '20')
  await form.user.type(distributedInput, distributed)

  return { ...form, receivedInput, distributedInput }
}

describe('EventRegistrationForm — cadastro de eventos', () => {
  it('mostra os materiais do curso e limpa as quantidades ao trocar de curso', async () => {
    const form = await fillDraft()

    expect(screen.queryByRole('option', {
      name: 'Curso inativo',
    })).not.toBeInTheDocument()
    expect(screen.queryByRole('spinbutton', {
      name: 'Quantidade recebida de Kit estojo',
    })).not.toBeInTheDocument()

    await form.user.selectOptions(form.course, 'course-b')

    expect(screen.queryByRole('spinbutton', {
      name: 'Quantidade recebida de Apostila de combate a incendio',
    })).not.toBeInTheDocument()
    expect(screen.getByRole('spinbutton', {
      name: 'Quantidade recebida de Kit estojo',
    })).toHaveValue(null)
    expect(screen.getByRole('spinbutton', {
      name: 'Quantidade entregue aos alunos de Kit estojo',
    })).toHaveValue(null)

    await form.user.selectOptions(form.course, 'course-a')

    expect(screen.getByRole('spinbutton', {
      name: 'Quantidade recebida de Apostila de combate a incendio',
    })).toHaveValue(null)
    expect(registerEvent).not.toHaveBeenCalled()
  })

  it('impede o envio quando a entrega aos alunos supera o recebido', async () => {
    const form = await fillDraft('21')

    expect(form.distributedInput).toBeInvalid()

    await form.user.click(
      screen.getByRole('button', { name: 'Cadastrar evento' }),
    )
    expect(registerEvent).not.toHaveBeenCalled()

    const element = form.number.closest('form')
    if (!element) throw new Error('Formulário não encontrado.')

    fireEvent.submit(element)

    expect(screen.getByRole('alert')).toHaveTextContent(
      'A entrega aos alunos nao pode superar o recebido.',
    )
    expect(registerEvent).not.toHaveBeenCalled()
    expect(form.onBusyChange).not.toHaveBeenCalled()
    expect(form.distributedInput).toHaveValue(21)
  })

  it('preserva o preenchimento e o rascunho quando o cadastro falha', async () => {
    vi.mocked(registerEvent).mockRejectedValueOnce(
      new Error('Ja existe um evento com este numero.'),
    )
    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cadastrar evento' }),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Ja existe um evento com este numero.',
    )
    expect(form.number).toHaveValue(' EVT-001 ')
    expect(form.course).toHaveValue('course-a')
    expect(form.receivedInput).toHaveValue(20)
    expect(form.distributedInput).toHaveValue(15)
    expect(form.number).toBeEnabled()
    expect(form.onRegistered).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)
  })

  it('envia os dados corretos e limpa o formulário após sucesso', async () => {
    vi.mocked(registerEvent).mockResolvedValueOnce(registered)
    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cadastrar evento' }),
    )

    await waitFor(() => {
      expect(form.onRegistered).toHaveBeenCalledExactlyOnceWith(registered)
    })

    expect(registerEvent).toHaveBeenCalledExactlyOnceWith({
      number: 'EVT-001',
      courseId: 'course-a',
      items: [{
        materialCode: 'PR.0354',
        receivedQuantity: 20,
        distributedQuantity: 15,
      }],
    })
    expect(form.number).toHaveValue('')
    expect(form.course).toHaveValue('')
    expect(screen.queryByRole('spinbutton')).not.toBeInTheDocument()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)
    expect(form.onBusyChange).toHaveBeenCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)

    await form.user.selectOptions(form.course, 'course-a')

    expect(screen.getByRole('spinbutton', {
      name: 'Quantidade recebida de Apostila de combate a incendio',
    })).toHaveValue(null)
  })
})

describe('EventRegistrationForm — limpeza de erros', () => {
  it.each(['numero', 'recebido', 'entregue'] as const)(
    'remove o erro ao editar %s e preserva os demais dados do rascunho',
    async (field) => {
      vi.mocked(registerEvent).mockRejectedValueOnce(
        new Error('Ja existe um evento com este numero.'),
      )
      const form = await fillDraft()

      await form.user.click(
        screen.getByRole('button', { name: 'Cadastrar evento' }),
      )

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Ja existe um evento com este numero.',
      )

      const input = field === 'numero'
        ? form.number
        : field === 'recebido'
          ? form.receivedInput
          : form.distributedInput

      await form.user.clear(input)

      expect(screen.queryByRole('alert')).not.toBeInTheDocument()

      const value = field === 'numero'
        ? 'EVT-002'
        : field === 'recebido'
          ? '22'
          : '16'

      await form.user.type(input, value)

      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
      expect(form.number).toHaveValue(
        field === 'numero' ? 'EVT-002' : ' EVT-001 ',
      )
      expect(form.course).toHaveValue('course-a')
      expect(form.receivedInput).toHaveValue(
        field === 'recebido' ? 22 : 20,
      )
      expect(form.distributedInput).toHaveValue(
        field === 'entregue' ? 16 : 15,
      )
      expect(registerEvent).toHaveBeenCalledTimes(1)
      expect(form.onRegistered).not.toHaveBeenCalled()
      expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
      expect(screen.getByRole('button', {
        name: 'Cadastrar evento',
      })).toBeEnabled()
    },
  )
})
