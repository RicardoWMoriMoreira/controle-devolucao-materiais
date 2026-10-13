import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { Course, CourseEvent } from '../services/events'
import { listMaterials, SessionExpiredError } from '../services/events'
import type { Material } from '../services/events'
import { registerEvent } from '../services/eventRegistration'
import './EventRegistrationForm.css'

type Props = {
  courses: Course[]
  disabled?: boolean
  onRegistered: (event: CourseEvent) => void
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
  onDirtyChange?: (dirty: boolean) => void
}

type Quantities = {
  received: string
  distributed: string
}

export default function EventRegistrationForm({
  courses,
  disabled = false,
  onRegistered,
  onSessionExpired,
  onBusyChange,
  onDirtyChange,
}: Props) {
  const [number, setNumber] = useState('')
  const [courseId, setCourseId] = useState('')
  const [quantities, setQuantities] = useState<Record<string, Quantities>>({})
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const lock = useRef(false)

  const [materials, setMaterials] = useState<Material[]>([])
  const [materialsError, setMaterialsError] = useState('')
  const [materialsLoading, setMaterialsLoading] = useState(true)
  const [materialsAttempt, setMaterialsAttempt] = useState(0)

  const sessionExpiredCallback = useRef(onSessionExpired)

  useEffect(() => {
    sessionExpiredCallback.current = onSessionExpired
  }, [onSessionExpired])

  useEffect(() => {
    const controller = new AbortController()


    listMaterials(controller.signal)
      .then((loaded) => {
        if (!controller.signal.aborted) {
          setMaterials(loaded)
        }
      })
      .catch((cause: unknown) => {
        if (controller.signal.aborted) return

        if (cause instanceof SessionExpiredError) {
          sessionExpiredCallback.current()
          return
        }

        setMaterialsError('Não foi possível carregar os nomes dos materiais.')
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setMaterialsLoading(false)
        }
      })

    return () => controller.abort()
  }, [materialsAttempt])

  const materialNames = new Map(
    materials.map((material) => [material.code, material.description]),
  )

  const activeCourses = courses.filter((course) => course.active)
  const selectedCourse = activeCourses.find((course) => course.id === courseId)
  const codes = selectedCourse?.materialCodes ?? []

  function reportDraft(
    nextNumber: string,
    nextCourseId: string,
    nextQuantities: Record<string, Quantities>,
  ) {
    const dirty = nextNumber !== ''
      || nextCourseId !== ''
      || Object.values(nextQuantities).some(
        (value) => value.received !== '' || value.distributed !== '',
      )

    onDirtyChange?.(dirty)
  }

  function changeNumber(value: string) {
    setNumber(value)
    setError('')
    reportDraft(value, courseId, quantities)
  }

  function selectCourse(id: string) {
    reportDraft(number, id, {})
    setCourseId(id)
    setQuantities({})
    setError('')
  }

  function updateQuantity(
    code: string,
    field: keyof Quantities,
    value: string,
  ) {
    const updated = {
      ...quantities,
      [code]: {
        received: quantities[code]?.received ?? '',
        distributed: quantities[code]?.distributed ?? '',
        [field]: value,
      },
    }

    setQuantities(updated)
    setError('')
    reportDraft(number, courseId, updated)
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (lock.current || disabled) return

    setError('')

    if (!number.trim() || !selectedCourse || codes.length === 0) {
      setError('Informe o numero e selecione um curso com materiais.')
      return
    }

    const items = codes.map((materialCode) => ({
      materialCode,
      receivedQuantity: Number(quantities[materialCode]?.received),
      distributedQuantity: Number(quantities[materialCode]?.distributed),
    }))

    const invalid = items.some((item) => {
      const values = quantities[item.materialCode]

      return !values?.received.trim()
        || !values?.distributed.trim()
        || !Number.isInteger(item.receivedQuantity)
        || !Number.isInteger(item.distributedQuantity)
        || item.receivedQuantity < 0
        || item.distributedQuantity < 0
        || item.receivedQuantity > 2147483647
        || item.distributedQuantity > item.receivedQuantity
    })

    if (invalid) {
      setError(
        'Preencha todas as quantidades com inteiros nao negativos. A entrega aos alunos nao pode superar o recebido.',
      )
      return
    }

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)

    try {
      const registered = await registerEvent({
        number: number.trim(),
        courseId: selectedCourse.id,
        items,
      })

      setNumber('')
      setCourseId('')
      setQuantities({})
      onDirtyChange?.(false)
      onRegistered(registered)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicacao. Consulte o evento antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  return (
    <section className="registration" aria-labelledby="registration-title">
      <h3 id="registration-title">Cadastrar evento</h3>
      <p>Selecione o curso e informe as quantidades de cada material.</p>

      {materialsLoading && (
        <p role="status">Carregando nomes dos materiais...</p>
      )}

      {materialsError && (
        <div>
          <p className="error" role="alert">{materialsError}</p>
          <button
            type="button"
            onClick={() => {
              setMaterialsLoading(true)
              setMaterialsError('')
              setMaterialsAttempt((current) => current + 1)
            }}
          >
            Tentar carregar nomes novamente
          </button>
        </div>
      )}

      {activeCourses.length === 0 ? (
        <p>Nenhum curso ativo disponivel para cadastro.</p>
      ) : (
        <form onSubmit={handleSubmit}>
          <fieldset disabled={saving || disabled}>
            <legend className="visually-hidden">Dados do novo evento</legend>
            <div className="registration-fields">
              <div>
                <label htmlFor="event-number">Numero do evento</label>
                <input
                  id="event-number"
                  value={number}
                  onChange={(event) => changeNumber(event.target.value)}
                  required
                />
              </div>
              <div>
                <label htmlFor="event-course">Curso</label>
                <select
                  id="event-course"
                  value={courseId}
                  onChange={(event) => selectCourse(event.target.value)}
                  required
                >
                  <option value="">Selecione um curso</option>
                  {activeCourses.map((course) => (
                    <option key={course.id} value={course.id}>
                      {course.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {selectedCourse && codes.length === 0 && (
              <p>Este curso nao possui materiais na composicao.</p>
            )}

            {codes.length > 0 && (
              <div className="events-table-container">
                <table className="events-table">
                  <caption>Materiais previstos para o curso</caption>
                  <thead>
                    <tr>
                      <th scope="col">Material</th>
                      <th scope="col">Recebido</th>
                      <th scope="col">Entregue aos alunos</th>
                      <th scope="col">A devolver (previa)</th>
                    </tr>
                  </thead>
                  <tbody>
                    {codes.map((code) => {
                      const materialName = materialNames.get(code) ?? code
                      const values = quantities[code]
                      const received = Number(values?.received)
                      const distributed = Number(values?.distributed)
                      const valid = Boolean(
                        values?.received.trim()
                        && values?.distributed.trim()
                        && Number.isInteger(received)
                        && Number.isInteger(distributed)
                        && received >= 0
                        && distributed >= 0
                        && distributed <= received,
                      )

                      return (
                        <tr key={code}>
                          <th scope="row">{materialName}</th>
                          <td>
                            <input
                              type="number"
                              min="0"
                              max="2147483647"
                              step="1"
                              required
                              aria-label={`Quantidade recebida de ${materialName}`}
                              value={values?.received ?? ''}
                              onChange={(event) => {
                                updateQuantity(code, 'received', event.target.value)
                              }}
                            />
                          </td>
                          <td>
                            <input
                              type="number"
                              min="0"
                              max={values?.received || '2147483647'}
                              step="1"
                              required
                              aria-label={`Quantidade entregue aos alunos de ${materialName}`}
                              value={values?.distributed ?? ''}
                              onChange={(event) => {
                                updateQuantity(code, 'distributed', event.target.value)
                              }}
                            />
                          </td>
                          <td className="quantity return-quantity">
                            {valid ? received - distributed : '—'}
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {error && <p className="error" role="alert">{error}</p>}

            <button type="submit" disabled={codes.length === 0}>
              {saving ? 'Cadastrando...' : 'Cadastrar evento'}
            </button>
          </fieldset>
        </form>
      )}
    </section>
  )
}
