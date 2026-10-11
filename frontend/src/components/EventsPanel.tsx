import { useEffect, useRef, useState } from 'react'
import {
  listCourses,
  listEvents,
  SessionExpiredError,
} from '../services/events'
import type {
  Course,
  CourseEvent,
  ReturnStatus,
} from '../services/events'
import { confirmReturn, reopenReturn } from '../services/eventReturns'
import { downloadEventReport } from '../services/reports'
import './EventsPanel.css'

type Props = {
  onSessionExpired: () => void
}

type Result = {
  key: string
  events: CourseEvent[]
  courses: Course[]
  error: string
}

const statusLabels: Record<ReturnStatus, string> = {
  NAO_ENTREGUE: 'Não entregue',
  ENTREGUE: 'Entregue',
  SEM_MATERIAIS_A_DEVOLVER: 'Sem materiais a devolver',
}

export default function EventsPanel({ onSessionExpired }: Props) {
  const [status, setStatus] = useState<ReturnStatus | ''>('')
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<Result | null>(null)
  const [changing, setChanging] = useState<string | null>(null)
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [downloading, setDownloading] = useState(false)
  const downloadLock = useRef(false)
  const actionLock = useRef(false)
  const key = `${status}:${attempt}`
  const loading = result?.key !== key

  useEffect(() => {
    const controller = new AbortController()

    Promise.all([
      listEvents(status, controller.signal),
      listCourses(controller.signal),
    ])
      .then(([events, courses]) => {
        if (!controller.signal.aborted) {
          setResult({ key, events, courses, error: '' })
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
          error: 'Não foi possível carregar os eventos. Tente novamente.',
        })
      })

    return () => controller.abort()
  }, [status, key, onSessionExpired])

  async function handleDownload() {
    if (downloadLock.current) return

    downloadLock.current = true
    setDownloading(true)
    setActionError('')

    try {
      await downloadEventReport(status)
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
    }
  }

  async function handleReturn(event: CourseEvent) {
    if (actionLock.current || loading) return
    if (event.returnStatus === 'SEM_MATERIAIS_A_DEVOLVER') return

    actionLock.current = true
    setChanging(event.number)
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
    }
  }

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
          <label htmlFor="status-filter">Status da devolução</label>
          <select
            id="status-filter" disabled={changing !== null}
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
            disabled={loading || changing !== null}
            onClick={() => setAttempt((value) => value + 1)}
          >
            Atualizar
          </button>
          <button
            type="button"
            disabled={downloading || loading || changing !== null}
            onClick={handleDownload}
          >
            {downloading ? 'Gerando PDF...' : 'Baixar PDF'}
          </button>
        </div>
      </div>

      {actionError && <p className="error" role="alert">{actionError}</p>}
      {notice && <p className="success-message" role="status">{notice}</p>}

      {loading ? (
        <p role="status">Carregando eventos...</p>
      ) : result?.error ? (
        <p className="error" role="alert">{result.error}</p>
      ) : result?.events.length === 0 ? (
        <p role="status">Nenhum evento encontrado para este filtro.</p>
      ) : (
        <div className="events-table-container">
          <table className="events-table">
            <caption>
              {result?.events.length} evento(s) encontrado(s)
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
            {result?.events.map((event) => (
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
                    <td>{item.materialCode}</td>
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
                            disabled={loading || changing !== null}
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
        </div>
      )}
    </section>
  )
}


