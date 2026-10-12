import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { getCurrentUser, logout } from './services/auth'
import { listCourses, listEvents, listMaterials } from './services/events'
import { registerMaterial } from './services/materialManagement'
import App from './App'

vi.mock('./services/materialManagement', () => ({
  registerMaterial: vi.fn(),
  deactivateMaterial: vi.fn(),
  reactivateMaterial: vi.fn(),
}))

vi.mock('./services/auth', () => ({
  getCurrentUser: vi.fn(),
  getCsrf: vi.fn(),
  login: vi.fn(),
  logout: vi.fn(),
}))

vi.mock('./services/events', async (importOriginal) => {
  const original = await importOriginal<typeof import('./services/events')>()

  return {
    ...original,
    listCourses: vi.fn(),
    listEvents: vi.fn(),
    listMaterials: vi.fn(),
  }
})

beforeEach(() => {
  vi.mocked(getCurrentUser).mockResolvedValue({ username: 'ricardo' })
  vi.mocked(listCourses).mockResolvedValue([])
  vi.mocked(listEvents).mockResolvedValue([])
  vi.mocked(listMaterials).mockResolvedValue([])
})

async function openMaterials() {
  const user = userEvent.setup()
  render(<App />)

  await screen.findByRole('heading', { name: 'Eventos' })
  await user.click(screen.getByRole('button', { name: 'Materiais' }))

  const code = await screen.findByRole('textbox', { name: 'Código' })
  const description = screen.getByRole('textbox', {
    name: 'Nome / descrição',
  })

  await waitFor(() => expect(code).toBeEnabled())

  return { user, code, description }
}

async function fillDraft() {
  const form = await openMaterials()

  await form.user.type(form.code, 'MAT-RASCUNHO')
  await form.user.type(form.description, 'Material de teste')

  return form
}

describe('App — navegação com alterações não salvas', () => {
  it('mantém a seção e o rascunho ao recusar a troca e a saída', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cursos' }),
    )

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('heading', { name: 'Materiais' })).toBeVisible()
    expect(screen.queryByRole('heading', { name: 'Cursos' })).not.toBeInTheDocument()
    expect(form.code).toHaveValue('MAT-RASCUNHO')
    expect(form.description).toHaveValue('Material de teste')

    await form.user.click(screen.getByRole('button', { name: 'Sair' }))

    expect(confirm).toHaveBeenCalledTimes(2)
    expect(logout).not.toHaveBeenCalled()
    expect(form.code).toHaveValue('MAT-RASCUNHO')
    expect(form.description).toHaveValue('Material de teste')
  })

  it('troca de seção e descarta o rascunho quando o usuário confirma', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cursos' }),
    )

    await screen.findByRole('heading', { name: 'Cursos' })
    expect(confirm).toHaveBeenCalledTimes(1)
    expect(screen.queryByRole('textbox', { name: 'Código' })).not.toBeInTheDocument()

    await form.user.click(
      screen.getByRole('button', { name: 'Materiais' }),
    )

    const code = await screen.findByRole('textbox', { name: 'Código' })
    await waitFor(() => expect(code).toBeEnabled())

    expect(code).toHaveValue('')
    expect(screen.getByRole('textbox', {
      name: 'Nome / descrição',
    })).toHaveValue('')
    expect(confirm).toHaveBeenCalledTimes(1)
  })

  it('navega sem confirmação quando o formulário está vazio', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = await openMaterials()

    await form.user.click(
      screen.getByRole('button', { name: 'Cursos' }),
    )

    await screen.findByRole('heading', { name: 'Cursos' })

    expect(confirm).not.toHaveBeenCalled()
    expect(screen.queryByRole('textbox', { name: 'Código' })).not.toBeInTheDocument()
  })

  it('mantém o rascunho sem confirmação ao clicar na seção já aberta', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Materiais' }),
    )

    expect(confirm).not.toHaveBeenCalled()
    expect(screen.getByRole('heading', { name: 'Materiais' })).toBeVisible()
    expect(form.code).toHaveValue('MAT-RASCUNHO')
    expect(form.description).toHaveValue('Material de teste')
  })
})

describe('App — operações pendentes', () => {
  it('bloqueia a navegação durante o cadastro e a libera após sucesso', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    let complete!: () => void

    vi.mocked(registerMaterial).mockImplementationOnce(() =>
      new Promise((resolve) => {
        complete = () => resolve({
          code: 'MAT-RASCUNHO',
          description: 'Material de teste',
          type: 'APOSTILA',
          active: true,
        })
      }),
    )

    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cadastrar material' }),
    )

    expect(screen.getByRole('button', { name: 'Processando...' })).toBeDisabled()
    expect(form.code).toBeDisabled()

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeDisabled()
    }

    await form.user.click(screen.getByRole('button', { name: 'Cursos' }))
    await form.user.click(screen.getByRole('button', { name: 'Sair' }))

    expect(screen.getByRole('heading', { name: 'Materiais' })).toBeVisible()
    expect(logout).not.toHaveBeenCalled()
    expect(confirm).not.toHaveBeenCalled()
    expect(registerMaterial).toHaveBeenCalledExactlyOnceWith({
      code: 'MAT-RASCUNHO',
      description: 'Material de teste',
      type: 'APOSTILA',
    })

    await act(async () => {
      complete()
    })

    await waitFor(() => expect(form.code).toBeEnabled())

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeEnabled()
    }

    expect(form.code).toHaveValue('')
    expect(form.description).toHaveValue('')

    await form.user.click(screen.getByRole('button', { name: 'Cursos' }))
    await screen.findByRole('heading', { name: 'Cursos' })

    expect(confirm).not.toHaveBeenCalled()
  })

  it('libera a navegação após falha e mantém o rascunho protegido', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    let fail!: (error: Error) => void

    vi.mocked(registerMaterial).mockImplementationOnce(() =>
      new Promise((_resolve, reject) => {
        fail = reject
      }),
    )

    const form = await fillDraft()

    await form.user.click(
      screen.getByRole('button', { name: 'Cadastrar material' }),
    )

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeDisabled()
    }

    await act(async () => {
      fail(new Error('Código já cadastrado.'))
    })

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Código já cadastrado.',
    )

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeEnabled()
    }

    expect(form.code).toBeEnabled()
    expect(form.code).toHaveValue('MAT-RASCUNHO')
    expect(form.description).toHaveValue('Material de teste')
    expect(screen.getByRole('button', {
      name: 'Cadastrar material',
    })).toBeEnabled()

    await form.user.click(screen.getByRole('button', { name: 'Cursos' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('heading', { name: 'Materiais' })).toBeVisible()
    expect(form.code).toHaveValue('MAT-RASCUNHO')
    expect(form.description).toHaveValue('Material de teste')
  })
})
