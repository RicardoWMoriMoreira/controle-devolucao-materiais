import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import {
  listCourses,
  listMaterials,
  SessionExpiredError,
} from '../services/events'
import type { Course, Material } from '../services/events'
import { registerCourse, deactivateCourse, reactivateCourse } from '../services/courseManagement'
import CourseCompositionForm from './CourseCompositionForm'
import './CoursesPanel.css'

type Props = {
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
  onDirtyChange?: (dirty: boolean) => void
}

type Result = {
  attempt: number
  courses: Course[]
  materials: Material[]
  error: string
}

function normalizeSearch(value: string): string {
  return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
}

export default function CoursesPanel({
  onSessionExpired,
  onBusyChange,
  onDirtyChange,
}: Props) {
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState<'all' | 'active' | 'inactive'>('all')
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<Result | null>(null)
  const [name, setName] = useState('')
  const [selectedCodes, setSelectedCodes] = useState<string[]>([])
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editing, setEditing] = useState<Course | null>(null)
  const lock = useRef(false)
  const loading = result?.attempt !== attempt
  const registrationDirty = name !== '' || selectedCodes.length > 0

  useEffect(() => {
    const controller = new AbortController()

    Promise.all([
      listCourses(controller.signal),
      listMaterials(controller.signal),
    ])
      .then(([courses, materials]) => {
        if (!controller.signal.aborted) {
          setResult({ attempt, courses, materials, error: '' })
        }
      })
      .catch((cause: unknown) => {
        if (controller.signal.aborted) return

        if (cause instanceof SessionExpiredError) {
          onSessionExpired()
          return
        }

        setResult({
          attempt,
          courses: [],
          materials: [],
          error: 'Não foi possível carregar os cursos e materiais. Tente novamente.',
        })
      })

    return () => controller.abort()
  }, [attempt, onSessionExpired])

  const activeMaterials = result?.materials.filter(
    (material) => material.active,
  ) ?? []

  const materialNames = new Map(
    result?.materials.map((material) => [
      material.code,
      material.description,
    ]) ?? [],
  )

  const searchedText = normalizeSearch(search.trim())

  const visibleCourses = (result?.courses ?? []).filter((course) => {
    const matchesStatus = filter === 'all'
      || (filter === 'active' && course.active)
      || (filter === 'inactive' && !course.active)

    return matchesStatus && normalizeSearch(course.name).includes(searchedText)
  })

  function changeName(value: string) {
    setName(value)
    onDirtyChange?.(value !== '' || selectedCodes.length > 0)
  }

  function toggleMaterial(code: string, checked: boolean) {
    const updated = checked
      ? [...new Set([...selectedCodes, code])]
      : selectedCodes.filter((selected) => selected !== code)

    setSelectedCodes(updated)
    onDirtyChange?.(name !== '' || updated.length > 0)
  }

  function handleEdit(course: Course) {
    if (lock.current || loading || editing !== null) return

    if (registrationDirty && !window.confirm(
      'Há um cadastro de curso não salvo. Deseja descartá-lo para editar a composição?',
    )) return

    setName('')
    setSelectedCodes([])
    onDirtyChange?.(false)
    setError('')
    setNotice('')
    setEditing(course)
  }

  async function handleReactivate(course: Course) {
    if (lock.current || loading || registrationDirty || editing !== null || course.active) return

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)
    setError('')
    setNotice('')

    try {
      await reactivateCourse(course.id)
      setNotice(`Curso "${course.name}" reativado.`)
      setAttempt((current) => current + 1)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Atualize a lista antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  async function handleDeactivate(course: Course) {
    if (lock.current || loading || registrationDirty || editing !== null || !course.active) return

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)
    setError('')
    setNotice('')

    try {
      await deactivateCourse(course.id)
      setNotice(`Curso "${course.name}" inativado. Os eventos existentes foram preservados.`)
      setAttempt((current) => current + 1)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Atualize a lista antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (lock.current || loading || result?.error) return

    setError('')
    setNotice('')

    if (!name.trim()) {
      setError('Informe o nome do curso.')
      return
    }

    const activeCodes = new Set(
      activeMaterials.map((material) => material.code),
    )

    if (selectedCodes.some((code) => !activeCodes.has(code))) {
      setError('Há materiais selecionados que estão inativos. Revise a composição.')
      return
    }

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)

    try {
      const course = await registerCourse({
        name: name.trim(),
        materialCodes: selectedCodes,
      })

      setName('')
      setSelectedCodes([])
      onDirtyChange?.(false)
      setNotice(`Curso "${course.name}" cadastrado.`)
      setAttempt((current) => current + 1)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Consulte a lista antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  return (
    <section className="courses-panel" aria-labelledby="courses-title">
      <div className="courses-toolbar">
        <div>
          <h2 id="courses-title">Cursos</h2>
          <p>Cadastre cursos e consulte sua composição de materiais.</p>
        </div>
        <button
          type="button"
          disabled={registrationDirty || loading || saving || editing !== null}
          onClick={() => setAttempt((current) => current + 1)}
        >
          Atualizar cursos e materiais
        </button>
      </div>

      {notice && <p className="success-message" role="status">{notice}</p>}

      {loading ? (
        <p role="status">Carregando cursos e materiais...</p>
      ) : result?.error ? (
        <p className="error" role="alert">{result.error}</p>
      ) : (
        <>
          {editing ? (
            <CourseCompositionForm
              key={editing.id}
              course={editing}
              onDirtyChange={onDirtyChange}
              onBusyChange={onBusyChange}
              materials={result?.materials ?? []}
              onSessionExpired={onSessionExpired}
              onCancel={() => setEditing(null)}
              onSaved={(course) => {
                setEditing(null)
                setError('')
                setNotice(`Composição do curso "${course.name}" atualizada.`)
                setAttempt((current) => current + 1)
              }}
            />
          ) : (
          <form className="course-registration" onSubmit={handleSubmit}>
            <fieldset disabled={saving}>
              <legend>Cadastrar curso</legend>

              <label htmlFor="course-name">Nome do curso</label>
              <input
                id="course-name"
                value={name}
                onChange={(event) => changeName(event.target.value)}
                required
              />

              <fieldset className="course-materials">
                <legend>Materiais ativos para a composição</legend>

                {activeMaterials.length === 0 ? (
                  <p>Nenhum material ativo disponível.</p>
                ) : activeMaterials.map((material) => (
                  <label className="material-choice" key={material.code}>
                    <input
                      type="checkbox"
                      checked={selectedCodes.includes(material.code)}
                      onChange={(event) => {
                        toggleMaterial(material.code, event.target.checked)
                      }}
                    />
                    <span>
                      <strong>{material.code}</strong>
                      {' — '}
                      {material.description}
                    </span>
                  </label>
                ))}
              </fieldset>

              <p>
                {selectedCodes.length} material(is) selecionado(s).
                {' '}É possível cadastrar um curso sem materiais e definir
                sua composição posteriormente.
              </p>

              {error && <p className="error" role="alert">{error}</p>}

              <button type="submit">
                {saving ? 'Cadastrando...' : 'Cadastrar curso'}
              </button>
            </fieldset>
          </form>
          )}

          <div className="courses-controls">
            <div className="course-search-field">
              <label htmlFor="course-search">Pesquisar pelo nome do curso</label>
              <input
                id="course-search"
                type="search"
                placeholder="Ex.: brigada ou curso de teste"
                value={search}
                disabled={saving || editing !== null}
                onChange={(event) => setSearch(event.target.value)}
              />
            </div>

            {search.length > 0 && (
              <button
                type="button"
                disabled={saving || editing !== null}
                onClick={() => setSearch('')}
              >
                Limpar pesquisa
              </button>
            )}

            <label htmlFor="course-filter">Situação</label>
            <select
              id="course-filter"
              value={filter}
              disabled={saving || editing !== null}
              onChange={(event) => {
                setFilter(event.target.value as 'all' | 'active' | 'inactive')
              }}
            >
              <option value="all">Todos</option>
              <option value="active">Ativos</option>
              <option value="inactive">Inativos</option>
            </select>
          </div>

          {visibleCourses.length === 0 ? (
            <p role="status">
              Nenhum curso encontrado para a pesquisa e a situação selecionadas.
            </p>
          ) : (
            <div className="events-table-container">
              <table className="events-table">
                <caption>{visibleCourses.length} curso(s) encontrado(s)</caption>
                <thead>
                  <tr>
                    <th scope="col">Curso</th>
                    <th scope="col">Composição</th>
                    <th scope="col">Situação</th>
                    <th scope="col">Ação</th>
                  </tr>
                </thead>
                <tbody>
                  {visibleCourses.map((course) => (
                    <tr key={course.id}>
                      <th scope="row">{course.name}</th>
                      <td>
                        {course.materialCodes.length === 0 ? (
                          'Sem materiais'
                        ) : (
                          <ul className="course-composition">
                            {course.materialCodes.map((code) => (
                              <li key={code}>
                                <strong>{code}</strong>
                                {' — '}
                                {materialNames.get(code) ?? 'Descrição indisponível'}
                              </li>
                            ))}
                          </ul>
                        )}
                      </td>
                      <td>{course.active ? 'Ativo' : 'Inativo'}</td>
                      <td>
                        {!course.active && (
                          <button
                            type="button"
                            disabled={registrationDirty || saving || editing !== null}
                            aria-label={`Reativar curso ${course.name}`}
                            onClick={() => handleReactivate(course)}
                          >
                            Reativar curso
                          </button>
                        )}
                        {course.active && (
                          <>
                            <button
                              type="button"
                              disabled={saving || editing !== null}
                              aria-label={`Editar composição do curso ${course.name}`}
                              onClick={() => handleEdit(course)}
                            >
                              Editar composição
                            </button>
                            <button
                              type="button"
                              disabled={registrationDirty || saving || editing !== null}
                              aria-label={`Inativar curso ${course.name}`}
                              onClick={() => handleDeactivate(course)}
                            >
                              Inativar curso
                            </button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  )
}
