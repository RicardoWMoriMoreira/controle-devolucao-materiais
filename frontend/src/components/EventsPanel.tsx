import { useCallback, useEffect, useRef, useState } from 'react'
import {
  listCourses,
  listEvents,
  listMaterials,
  SessionExpiredError,
} from '../services/events'
import type {
  Course,
  CourseEvent,
  Material,
  ReturnStatus,
} from '../services/events'
import { confirmReturn, reopenReturn } from '../services/eventReturns'
import { downloadEventReport } from '../services/reports'
import EventRegistrationForm from './EventRegistrationForm'
import EventCorrectionForm from './EventCorrectionForm'
import './EventsPanel.css'

type Props = {
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
  onDirtyChange?: (dirty: boolean) => void
}

type Result = {
  key: string
  events: CourseEvent[]
  courses: Course[]
  materials: Material[]
  error: string
}

const statusLabels: Record<ReturnStatus, string> = {
  NAO_ENTREGUE: 'Não entregue',
  ENTREGUE: 'Entregue',
  SEM_MATERIAIS_A_DEVOLVER: 'Sem materiais a devolver',
}

export default function EventsPanel({
  onSessionExpired,
  onBusyChange,
  onDirtyChange,
}: Props) {
  const [status, setStatus] = useState<ReturnStatus | ''>('')
  const [attempt, setAttempt] = useState(0)
  const [numberSearch, setNumberSearch] = useState('')
  const [result, setResult] = useState<Result | null>(null)
  const [changing, setChanging] = useState<string | null>(null)
  const [editing, setEditing] = useState<{
    event: CourseEvent
    materialCode: string
  } | null>(null)
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [downloading, setDownloading] = useState(false)
  const downloadLock = useRef(false)
  const actionLock = useRef(false)
  const formLock = useRef(false)
  const [formSaving, setFormSaving] = useState(false)
  const [registrationDirty, setRegistrationDirty] = useState(false)

  const handleRegistrationDirty = useCallback((dirty: boolean) => {
    setRegistrationDirty(dirty)
    onDirtyChange?.(dirty)
  }, [onDirtyChange])

  const handleFormBusy = useCallback((saving: boolean) => {
    formLock.current = saving
    setFormSaving(saving)
    onBusyChange?.(saving)
  }, [onBusyChange])
  const key = `${status}:${attempt}`
  const loading = result?.key !== key

  useEffect(() => {
    const controller = new AbortController()

    Promise.all([
      listEvents(status, controller.signal),
      listCourses(controller.signal),
      listMaterials(controller.signal),
    ])
      .then(([events, courses, materials]) => {
        if (!controller.signal.aborted) {
          setResult({ key, events, courses, materials, error: '' })
        }
      })
      .catch((cause: unknown) => {
        if (controller.signal.aborted) return

        if (cause instanceof SessionExpiredError) {
          onSessionExpired()
          return
        }

        setResult({
          key,
          events: [],
          courses: [],
          materials: [],
          error: 'Não foi possível carregar os eventos. Tente novamente.',
        })
      })

    return () => controller.abort()
  }, [status, key, onSessionExpired])

  async function handleDownload() {
    if (downloadLock.current || actionLock.current || formLock.current || loading || editing !== null) return

    downloadLock.current = true
    setDownloading(true)
    onBusyChange?.(true)
    setActionError('')

    try {
      await downloadEventReport(status, numberSearch)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setActionError(
        cause instanceof Error
          ? cause.message
          : 'Nao foi possivel baixar o relatorio.',
      )
    } finally {
      downloadLock.current = false
      setDownloading(false)
      onBusyChange?.(false)
    }
  }

  async function handleReturn(event: CourseEvent) {
    if (actionLock.current || downloadLock.current || formLock.current || loading || editing !== null) return
    if (event.returnStatus === 'SEM_MATERIAIS_A_DEVOLVER') return

    actionLock.current = true
    setChanging(event.number)
    onBusyChange?.(true)
    setActionError('')
    setNotice('')

    const reopening = event.returnStatus === 'ENTREGUE'

    try {
      if (reopening) {
        await reopenReturn(event.number)
      } else {
        await confirmReturn(event.number)
      }

      setNotice(
        `Evento ${event.number}: ${
          reopening ? 'devolução reaberta' : 'devolução confirmada'
        }.`,
      )
      setAttempt((value) => value + 1)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setActionError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Atualize a lista antes de tentar novamente.',
      )
    } finally {
      actionLock.current = false
      setChanging(null)
      onBusyChange?.(false)
    }
  }

  const searchedNumber = numberSearch.trim().toLowerCase()
  const visibleEvents = (result?.events ?? []).filter((event) =>
    event.number.toLowerCase().includes(searchedNumber),
  )

  const materialNames = new Map(
    result?.materials.map((material) => [
      material.code,
      material.description,
    ]) ?? [],
  )

  const pendingByMaterial = new Map<string, number>()

  for (const event of visibleEvents) {
    if (event.returnStatus !== 'NAO_ENTREGUE') continue

    for (const item of event.items) {
      if (item.returnQuantity <= 0) continue

      pendingByMaterial.set(
        item.materialCode,
        (pendingByMaterial.get(item.materialCode) ?? 0) +
          item.returnQuantity,
      )
    }
  }

  const pendingMaterialTotals = [...pendingByMaterial.entries()]
    .sort(([first], [second]) => first.localeCompare(second, 'pt-BR'))

  const courseNames = new Map(
    result?.courses.map((course) => [course.id, course.name]) ?? [],
  )

  return (
    <section className="events-panel" aria-labelledby="events-title">
      <div className="events-toolbar">
        <div>
          <h2 id="events-title">Eventos</h2>
          <p>Consulte os materiais e acompanhe as devoluções.</p>
        </div>

        <div className="events-controls">
          <label htmlFor="number-search">Pesquisar número do evento</label>
          <input
            id="number-search"
            type="search"
            placeholder="Ex.: 267778"
            value={numberSearch}
            disabled={formSaving || downloading || changing !== null || editing !== null}
            onChange={(event) => setNumberSearch(event.target.value)}
          />
          {numberSearch && (
            <button
              type="button"
              disabled={formSaving || downloading || changing !== null || editing !== null}
              onClick={() => setNumberSearch('')}
            >
              Limpar pesquisa
            </button>
          )}

          <label htmlFor="status-filter">Status da devolução</label>
          <select
            id="status-filter" disabled={registrationDirty || formSaving || downloading || (changing !== null || editing !== null)}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as ReturnStatus | '')
            }}
          >
            <option value="">Todos</option>
            <option value="NAO_ENTREGUE">Não entregue</option>
            <option value="ENTREGUE">Entregue</option>
            <option value="SEM_MATERIAIS_A_DEVOLVER">
              Sem materiais a devolver
            </option>
          </select>
          <button
            type="button"
            disabled={registrationDirty || formSaving || downloading || loading || (changing !== null || editing !== null)}
            onClick={() => {
              if (registrationDirty) return
              setAttempt((value) => value + 1)
            }}
          >
            Atualizar
          </button>
          <button
            type="button"
            disabled={formSaving || downloading || downloading || loading || (changing !== null || editing !== null)}
            onClick={handleDownload}
          >
            {downloading ? 'Gerando PDF...' : 'Baixar PDF'}
          </button>
        </div>
      </div>

      {!loading && result && !result.error && changing === null && editing === null && (
        <EventRegistrationForm
          courses={result.courses}
          onDirtyChange={handleRegistrationDirty}
          disabled={downloading}
          onBusyChange={handleFormBusy}
          onSessionExpired={onSessionExpired}
          onRegistered={(event) => {
            setActionError('')
            setNotice(`Evento ${event.number} cadastrado. A lista respeita o filtro selecionado.`)
            setAttempt((value) => value + 1)
          }}
        />
      )}

      {registrationDirty && (
        <p role="status">
          Há um cadastro de evento não salvo. Conclua o cadastro ou troque
          de seção para descartá-lo. O download do PDF permanece disponível.
        </p>
      )}

      {searchedNumber && (
        <p className="search-note">
          A tabela e o PDF consideram a pesquisa por número e o status selecionado.
        </p>
      )}

      {editing && (
        <EventCorrectionForm
          key={`${editing.event.number}:${editing.materialCode}`}
          event={editing.event}
          materialCode={editing.materialCode}
          materialDescription={materialNames.get(editing.materialCode)}
          onDirtyChange={onDirtyChange}
          onBusyChange={handleFormBusy}
          onSessionExpired={onSessionExpired}
          onCancel={() => setEditing(null)}
          onSaved={(updated) => {
            setEditing(null)
            setActionError('')
            setNotice(`Quantidades corrigidas no evento ${updated.number}. A lista respeita o filtro selecionado.`)
            setAttempt((value) => value + 1)
          }}
        />
      )}

      {actionError && <p className="error" role="alert">{actionError}</p>}
      {notice && <p className="success-message" role="status">{notice}</p>}

      {loading ? (
        <p role="status">Carregando eventos...</p>
      ) : result?.error ? (
        <p className="error" role="alert">{result.error}</p>
      ) : visibleEvents.length === 0 ? (
        <p role="status">Nenhum evento encontrado para o número e o status informados.</p>
      ) : (
        <div className="events-table-container">
          <table className="events-table">
            <caption>
              {visibleEvents.length} evento(s) encontrado(s)
            </caption>
            <thead>
              <tr>
                <th scope="col">Evento</th>
                <th scope="col">Curso</th>
                <th scope="col">Material</th>
                <th scope="col">Recebido</th>
                <th scope="col">Entregue aos alunos</th>
                <th scope="col">A devolver</th>
                <th scope="col">Status</th>
              </tr>
            </thead>
            {visibleEvents.map((event) => (
              <tbody key={event.number}>
                {event.items.map((item, index) => (
                  <tr key={item.materialCode}>
                    {index === 0 && (
                      <>
                        <th scope="rowgroup" rowSpan={event.items.length}>
                          {event.number}
                        </th>
                        <td rowSpan={event.items.length}>
                          {courseNames.get(event.courseId) ?? 'Curso indisponível'}
                        </td>
                      </>
                    )}
                    <td>
                      <strong>{item.materialCode}</strong>
                      <span className="event-material-description">
                        {materialNames.get(item.materialCode) ?? 'Descrição indisponível'}
                      </span>
                      {event.returnStatus !== 'ENTREGUE' && (
                        <button
                          type="button"
                          className="correction-action"
                          disabled={registrationDirty || formSaving || downloading || loading || changing !== null || editing !== null}
                          aria-label={`Corrigir quantidades de ${item.materialCode} do evento ${event.number}`}
                          onClick={() => {
                            setActionError('')
                            setNotice('')
                            setEditing({
                              event,
                              materialCode: item.materialCode,
                            })
                          }}
                        >
                          Corrigir quantidades
                        </button>
                      )}
                    </td>
                    <td className="quantity">{item.receivedQuantity}</td>
                    <td className="quantity">{item.distributedQuantity}</td>
                    <td className="quantity return-quantity">
                      {item.returnQuantity}
                    </td>
                    {index === 0 && (
                      <td rowSpan={event.items.length}>
                        <span className={`status-badge ${event.returnStatus}`}>
                          {statusLabels[event.returnStatus]}
                        </span>
                        {event.returnStatus !== 'SEM_MATERIAIS_A_DEVOLVER' && (
                          <button
                            type="button"
                            className="return-action"
                            disabled={registrationDirty || formSaving || downloading || loading || (changing !== null || editing !== null)}
                            aria-label={`${
                              event.returnStatus === 'ENTREGUE'
                                ? 'Reabrir devolução'
                                : 'Confirmar devolução'
                            } do evento ${event.number}`}
                            onClick={() => handleReturn(event)}
                          >
                            {changing === event.number
                              ? 'Salvando...'
                              : event.returnStatus === 'ENTREGUE'
                                ? 'Reabrir devolução'
                                : 'Confirmar devolução'}
                          </button>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            ))}
          </table>

          <section
            aria-labelledby="pending-material-totals-title"
            style={{ marginTop: '24px' }}
          >
            <h3 id="pending-material-totals-title">
              Totais pendentes por material
            </h3>
            <p>
              Soma das quantidades a devolver dos eventos não entregues
              exibidos acima. Considera a pesquisa e o filtro selecionados.
            </p>

            {pendingMaterialTotals.length === 0 ? (
              <p>Nenhum material pendente de devolução nesta listagem.</p>
            ) : (
              <table className="events-table">
                <caption>Resumo dos materiais a devolver</caption>
                <thead>
                  <tr>
                    <th scope="col">Código</th>
                    <th scope="col">Descrição</th>
                    <th scope="col">Total a devolver</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingMaterialTotals.map(([code, quantity]) => (
                    <tr key={code}>
                      <th scope="row">{code}</th>
                      <td>
                        {materialNames.get(code) ?? 'Descrição indisponível'}
                      </td>
                      <td className="quantity return-quantity">
                        {quantity}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </div>
      )}
    </section>
  )
}
