import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { getCurrentUser, logout } from './services/auth'
import {
  listCourses,
  listEvents,
  listMaterials,
  SessionExpiredError,
} from './services/events'
import { downloadEventReport } from './services/reports'
import { registerMaterial } from './services/materialManagement'
import App from './App'

vi.mock('./services/materialManagement', () => ({
  registerMaterial: vi.fn(),
  deactivateMaterial: vi.fn(),
  reactivateMaterial: vi.fn(),
}))

vi.mock('./services/reports', () => ({
  downloadEventReport: vi.fn(),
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

describe('App — consulta de sessão', () => {
  it('mostra o login quando não existe sessão autenticada', async () => {
    vi.mocked(getCurrentUser).mockResolvedValueOnce(null)

    render(<App />)

    expect(await screen.findByRole('button', {
      name: 'Entrar',
    })).toBeEnabled()
    expect(screen.getByRole('textbox', { name: 'Usuario' })).toBeVisible()
    expect(screen.getByLabelText('Senha')).toBeVisible()
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', {
      name: 'Tentar novamente',
    })).not.toBeInTheDocument()
    expect(listEvents).not.toHaveBeenCalled()
    expect(listCourses).not.toHaveBeenCalled()
    expect(listMaterials).not.toHaveBeenCalled()
  })

  it('mostra a opção de tentar novamente após falha de conexão', async () => {
    vi.mocked(getCurrentUser).mockRejectedValueOnce(
      new TypeError('Failed to fetch'),
    )

    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Não foi possível conectar ao sistema. Confira se a API está ligada.',
    )
    expect(screen.getByRole('button', {
      name: 'Tentar novamente',
    })).toBeEnabled()
    expect(screen.queryByRole('button', {
      name: 'Entrar',
    })).not.toBeInTheDocument()
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
    expect(listEvents).not.toHaveBeenCalled()
  })

  it('consulta a sessão novamente e abre o sistema após recuperação', async () => {
    vi.mocked(getCurrentUser).mockRejectedValueOnce(
      new Error('O sistema não respondeu em 10 segundos. Tente novamente.'),
    )
    const user = userEvent.setup()

    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'O sistema não respondeu em 10 segundos. Tente novamente.',
    )

    await user.click(
      screen.getByRole('button', { name: 'Tentar novamente' }),
    )

    await screen.findByRole('heading', { name: 'Eventos' })

    expect(getCurrentUser).toHaveBeenCalledTimes(2)
    expect(screen.getByText('ricardo', { selector: 'strong' })).toBeVisible()
    expect(screen.getByRole('navigation', {
      name: 'Seções do sistema',
    })).toBeVisible()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', {
      name: 'Tentar novamente',
    })).not.toBeInTheDocument()
  })
})

async function openReportDraft() {
  vi.mocked(listCourses).mockResolvedValue([{
    id: 'course-report',
    name: 'Curso para testar relatório',
    materialCodes: ['PR.0354'],
    active: true,
  }])

  const user = userEvent.setup()
  render(<App />)

  await screen.findByRole('textbox', { name: 'Numero do evento' })
  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Baixar PDF' })).toBeEnabled()
  })

  await user.selectOptions(
    screen.getByRole('combobox', { name: 'Status da devolução' }),
    'NAO_ENTREGUE',
  )

  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Baixar PDF' })).toBeEnabled()
    expect(screen.getByRole('textbox', {
      name: 'Numero do evento',
    })).toBeVisible()
  })

  await user.type(
    screen.getByRole('searchbox', { name: 'Pesquisar número do evento' }),
    '300001',
  )

  const number = screen.getByRole('textbox', { name: 'Numero do evento' })
  await user.type(number, 'TESTE-RASCUNHO')

  return { user, number }
}

describe('App — download do relatório', () => {
  beforeEach(() => {
    vi.mocked(downloadEventReport).mockReset()
  })

  it('envia os filtros, bloqueia a navegação e preserva o rascunho após sucesso', async () => {
    let complete!: () => void

    vi.mocked(downloadEventReport).mockImplementationOnce(() =>
      new Promise<void>((resolve) => {
        complete = resolve
      }),
    )

    const form = await openReportDraft()

    await form.user.click(screen.getByRole('button', { name: 'Baixar PDF' }))

    expect(downloadEventReport).toHaveBeenCalledExactlyOnceWith(
      'NAO_ENTREGUE',
      '300001',
    )
    expect(screen.getByRole('button', { name: 'Gerando PDF...' })).toBeDisabled()
    expect(form.number).toBeDisabled()
    expect(form.number).toHaveValue('TESTE-RASCUNHO')

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeDisabled()
    }

    await act(async () => {
      complete()
    })

    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Baixar PDF' })).toBeEnabled()
    })

    expect(form.number).toBeInTheDocument()
    expect(form.number).toBeEnabled()
    expect(form.number).toHaveValue('TESTE-RASCUNHO')

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeEnabled()
    }
  })

  it('mostra a falha, libera os controles e mantém o rascunho protegido', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    vi.mocked(downloadEventReport).mockRejectedValueOnce(
      new Error('Nao foi possivel gerar o relatorio. Tente novamente.'),
    )
    const form = await openReportDraft()

    await form.user.click(screen.getByRole('button', { name: 'Baixar PDF' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Nao foi possivel gerar o relatorio. Tente novamente.',
    )
    expect(screen.getByRole('button', { name: 'Baixar PDF' })).toBeEnabled()
    expect(form.number).toBeEnabled()
    expect(form.number).toHaveValue('TESTE-RASCUNHO')

    for (const name of ['Eventos', 'Materiais', 'Cursos', 'Sair']) {
      expect(screen.getByRole('button', { name })).toBeEnabled()
    }

    await form.user.click(screen.getByRole('button', { name: 'Cursos' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('heading', { name: 'Eventos' })).toBeVisible()
    expect(form.number).toHaveValue('TESTE-RASCUNHO')
  })

  it('retorna ao login quando a sessão expira durante o download', async () => {
    vi.mocked(downloadEventReport).mockRejectedValueOnce(
      new SessionExpiredError(),
    )
    const form = await openReportDraft()

    await form.user.click(screen.getByRole('button', { name: 'Baixar PDF' }))

    expect(await screen.findByRole('button', { name: 'Entrar' })).toBeEnabled()
    expect(screen.getByRole('alert')).toHaveTextContent(
      'Sua sessao expirou. Entre novamente.',
    )
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
    expect(screen.queryByRole('textbox', {
      name: 'Numero do evento',
    })).not.toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Usuario' })).toBeEnabled()
  })
})
