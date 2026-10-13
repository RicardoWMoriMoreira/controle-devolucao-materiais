import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Course, Material } from '../services/events'
import { updateCourseComposition } from '../services/courseManagement'
import CourseCompositionForm from './CourseCompositionForm'

vi.mock('../services/courseManagement', () => ({
  updateCourseComposition: vi.fn(),
}))

const course: Course = {
  id: 'a8fce5e3-8df5-4ee0-915d-22aca4c6c613',
  name: 'Curso de teste',
  materialCodes: ['PR.0354', 'SN.0201'],
  active: true,
}

const materials: Material[] = [
  {
    code: 'PR.0354',
    description: 'Apostila de combate a incendio',
    type: 'APOSTILA',
    active: true,
  },
  {
    code: 'SN.0201',
    description: 'Apostila de primeiros socorros',
    type: 'APOSTILA',
    active: true,
  },
  {
    code: 'MA.0037',
    description: 'Kit estojo',
    type: 'KIT_ESTOJO',
    active: true,
  },
]

function renderForm() {
  const callbacks = {
    onSaved: vi.fn(),
    onCancel: vi.fn(),
    onSessionExpired: vi.fn(),
    onBusyChange: vi.fn(),
    onDirtyChange: vi.fn(),
  }

  render(
    <CourseCompositionForm
      course={course}
      materials={materials}
      {...callbacks}
    />,
  )

  return {
    ...callbacks,
    user: userEvent.setup(),
    fire: screen.getByRole('checkbox', { name: /PR\.0354/ }),
    firstAid: screen.getByRole('checkbox', { name: /SN\.0201/ }),
    kit: screen.getByRole('checkbox', { name: /MA\.0037/ }),
  }
}

describe('CourseCompositionForm — alterações não salvas', () => {
  it('preserva a seleção ao recusar o descarte, mesmo mantendo a quantidade de materiais', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = renderForm()

    await form.user.click(form.fire)
    await form.user.click(form.kit)
    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(form.onCancel).not.toHaveBeenCalled()
    expect(form.fire).not.toBeChecked()
    expect(form.firstAid).toBeChecked()
    expect(form.kit).toBeChecked()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(updateCourseComposition).not.toHaveBeenCalled()
  })

  it('solicita o fechamento e limpa o aviso ao confirmar o descarte', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    const form = renderForm()

    await form.user.click(form.kit)
    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).toHaveBeenCalledTimes(1)
    expect(form.onCancel).toHaveBeenCalledTimes(1)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)
    expect(updateCourseComposition).not.toHaveBeenCalled()
  })

  it('remove o aviso ao restaurar os materiais originais em outra ordem', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    const form = renderForm()

    await form.user.click(form.fire)
    await form.user.click(form.kit)
    await form.user.click(form.kit)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)

    await form.user.click(form.fire)

    expect(form.fire).toBeChecked()
    expect(form.firstAid).toBeChecked()
    expect(form.kit).not.toBeChecked()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)

    await form.user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(confirm).not.toHaveBeenCalled()
    expect(form.onCancel).toHaveBeenCalledTimes(1)
    expect(updateCourseComposition).not.toHaveBeenCalled()
  })

  it('preserva a seleção e libera os controles quando salvar falha', async () => {
    vi.mocked(updateCourseComposition).mockRejectedValueOnce(
      new Error('A composição mudou. Consulte o curso novamente.'),
    )
    const form = renderForm()

    await form.user.click(form.fire)
    await form.user.click(form.kit)
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar composição' }),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'A composição mudou. Consulte o curso novamente.',
    )
    expect(updateCourseComposition).toHaveBeenCalledExactlyOnceWith(
      course.id,
      ['SN.0201', 'MA.0037'],
      ['PR.0354', 'SN.0201'],
    )
    expect(form.fire).not.toBeChecked()
    expect(form.firstAid).toBeChecked()
    expect(form.kit).toBeChecked()
    expect(form.kit).toBeEnabled()
    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeEnabled()
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onCancel).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(form.onBusyChange).toHaveBeenCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)
  })
})

describe('CourseCompositionForm — composição original', () => {
  it('envia a composição da abertura ao salvar a nova seleção', async () => {
    const updated: Course = {
      ...course,
      materialCodes: ['SN.0201', 'MA.0037'],
    }
    vi.mocked(updateCourseComposition).mockResolvedValueOnce(updated)
    const form = renderForm()

    await form.user.click(form.fire)
    await form.user.click(form.kit)
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar composição' }),
    )

    expect(updateCourseComposition).toHaveBeenCalledExactlyOnceWith(
      course.id,
      ['SN.0201', 'MA.0037'],
      ['PR.0354', 'SN.0201'],
    )
    expect(form.onSaved).toHaveBeenCalledExactlyOnceWith(updated)
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(false)
  })

  it('preserva a seleção e a composição original após conflito e nova tentativa', async () => {
    vi.mocked(updateCourseComposition).mockRejectedValue(
      new Error('A composição mudou. Consulte o curso novamente.'),
    )
    const form = renderForm()

    await form.user.click(form.fire)
    await form.user.click(form.kit)
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar composição' }),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'A composição mudou. Consulte o curso novamente.',
    )
    expect(form.fire).not.toBeChecked()
    expect(form.firstAid).toBeChecked()
    expect(form.kit).toBeChecked()
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)

    await form.user.click(form.fire)
    await form.user.click(
      screen.getByRole('button', { name: 'Salvar composição' }),
    )

    expect(updateCourseComposition).toHaveBeenCalledTimes(2)
    expect(updateCourseComposition).toHaveBeenNthCalledWith(
      2,
      course.id,
      ['SN.0201', 'MA.0037', 'PR.0354'],
      ['PR.0354', 'SN.0201'],
    )
    expect(form.fire).toBeChecked()
    expect(form.firstAid).toBeChecked()
    expect(form.kit).toBeChecked()
    expect(form.onSaved).not.toHaveBeenCalled()
    expect(form.onDirtyChange).toHaveBeenLastCalledWith(true)
    expect(form.onBusyChange).toHaveBeenLastCalledWith(false)
    expect(screen.getByRole('button', {
      name: 'Salvar composição',
    })).toBeEnabled()
  })
})
