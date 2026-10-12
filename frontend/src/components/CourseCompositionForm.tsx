import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { Course, Material } from '../services/events'
import { SessionExpiredError } from '../services/events'
import { updateCourseComposition } from '../services/courseManagement'

type Props = {
  course: Course
  materials: Material[]
  onSaved: (course: Course) => void
  onCancel: () => void
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
}

export default function CourseCompositionForm({
  course,
  materials,
  onSaved,
  onCancel,
  onSessionExpired,
  onBusyChange,
}: Props) {
  const [selectedCodes, setSelectedCodes] = useState(course.materialCodes)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const lock = useRef(false)

  const materialsByCode = new Map(
    materials.map((material) => [material.code, material]),
  )

  const availableCodes = [...new Set([
    ...course.materialCodes,
    ...materials.filter((material) => material.active)
      .map((material) => material.code),
  ])]

  function toggle(code: string, checked: boolean) {
    setSelectedCodes((current) => checked
      ? [...new Set([...current, code])]
      : current.filter((selected) => selected !== code),
    )
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (lock.current) return

    setError('')

    if (selectedCodes.some((code) => !materialsByCode.get(code)?.active)) {
      setError('Remova os materiais inativos ou indisponíveis antes de salvar.')
      return
    }

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)

    try {
      const updated = await updateCourseComposition(course.id, selectedCodes)
      onSaved(updated)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Consulte o curso antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  return (
    <form className="course-registration" onSubmit={handleSubmit}>
      <fieldset disabled={saving}>
        <legend>Editar composição: {course.name}</legend>
        <p>
          A nova composição será usada nos próximos cadastros de eventos.
          Os itens dos eventos existentes serão preservados.
        </p>

        <fieldset className="course-materials">
          <legend>Materiais do curso</legend>
          {availableCodes.length === 0 && (
            <p>Nenhum material ativo disponível.</p>
          )}
          {availableCodes.map((code) => {
            const material = materialsByCode.get(code)
            const selected = selectedCodes.includes(code)
            const unavailable = !material?.active

            return (
              <label className="material-choice" key={code}>
                <input
                  type="checkbox"
                  checked={selected}
                  disabled={unavailable && !selected}
                  onChange={(event) => toggle(code, event.target.checked)}
                />
                <span>
                  <strong>{code}</strong>
                  {' — '}
                  {material?.description ?? 'Descrição indisponível'}
                  {unavailable && ' (inativo ou indisponível — remova para salvar)'}
                </span>
              </label>
            )
          })}
        </fieldset>

        <p>{selectedCodes.length} material(is) selecionado(s).</p>
        {error && <p className="error" role="alert">{error}</p>}

        <button type="submit">
          {saving ? 'Salvando...' : 'Salvar composição'}
        </button>
        <button type="button" onClick={onCancel}>
          Cancelar
        </button>
      </fieldset>
    </form>
  )
}
