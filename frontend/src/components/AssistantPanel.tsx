import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import {
  askAssistant,
  AssistantSessionExpiredError,
} from '../services/assistant'
import type { AssistantReply } from '../services/assistant'

type Props = {
  onSessionExpired: () => void
  onBusyChange: (busy: boolean) => void
}

export default function AssistantPanel({
  onSessionExpired,
  onBusyChange,
}: Props) {
  const [question, setQuestion] = useState('')
  const [reply, setReply] = useState<AssistantReply | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const submitting = useRef(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (submitting.current || !question.trim()) return

    submitting.current = true
    setBusy(true)
    onBusyChange(true)
    setError('')
    setReply(null)

    try {
      setReply(await askAssistant(question))
    } catch (cause) {
      if (cause instanceof AssistantSessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error && cause.name !== 'TypeError'
          ? cause.message
          : 'Não foi possível conectar ao assistente. Tente novamente.',
      )
    } finally {
      submitting.current = false
      setBusy(false)
      onBusyChange(false)
    }
  }

  return (
    <section aria-labelledby="assistant-title">
      <h2 id="assistant-title">Assistente de pendências</h2>
      <p>
        Consulte materiais pendentes de devolução, em geral ou pelo
        número do evento. O assistente não altera cadastros.
      </p>
      <p>
        Exemplo: “Quais as pendências do evento 270183?”
        Filtros por curso, material e data ainda não estão disponíveis.
      </p>

      <form onSubmit={handleSubmit} aria-busy={busy}>
        <label htmlFor="assistant-question">Sua pergunta</label>
        <textarea
          id="assistant-question"
          value={question}
          onChange={(event) => {
            setQuestion(event.target.value)
            setReply(null)
            setError('')
          }}
          maxLength={1000}
          rows={3}
          required
          disabled={busy}
          aria-describedby="assistant-question-hint"
        />
        <p id="assistant-question-hint">
          Até 1000 caracteres. Mantenha o Ollama aberto no computador.
        </p>
        <button type="submit" disabled={busy || !question.trim()}>
          {busy ? 'Consultando...' : 'Consultar pendências'}
        </button>
      </form>

      {busy && (
        <p role="status">
          Interpretando sua pergunta e consultando as pendências...
        </p>
      )}

      {error && <p className="error" role="alert">{error}</p>}

      {reply && (
        <div aria-live="polite">
          <p role="status">{reply.message}</p>

          {reply.supported && reply.data && (
            <>
              <p>
                Pesquisa por número: {reply.data.numberSearch || 'todos'}.
                {' '}Eventos pendentes: {reply.data.pendingEventCount}.
              </p>
              <p>
                Consulta realizada em{' '}
                {new Date(reply.data.generatedAt).toLocaleString('pt-BR')}.
                Os dados representam o momento da consulta.
              </p>

              {reply.data.materialTotals.length > 0 && (
                <div style={{ overflowX: 'auto' }}>
                  <table className="events-table">
                    <caption>Totais pendentes por material</caption>
                    <thead>
                      <tr>
                        <th scope="col">Código</th>
                        <th scope="col">Descrição</th>
                        <th scope="col">Total a devolver</th>
                      </tr>
                    </thead>
                    <tbody>
                      {reply.data.materialTotals.map((item) => (
                        <tr key={item.materialCode}>
                          <th scope="row">{item.materialCode}</th>
                          <td>{item.description}</td>
                          <td className="quantity">{item.quantity}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {reply.data.events.map((event) => (
                <section key={event.eventNumber}>
                  <h3>Evento {event.eventNumber}</h3>
                  <p>{event.courseName}</p>
                  <div style={{ overflowX: 'auto' }}>
                    <table className="events-table">
                      <caption>
                        Materiais pendentes do evento {event.eventNumber}
                      </caption>
                      <thead>
                        <tr>
                          <th scope="col">Código</th>
                          <th scope="col">Descrição</th>
                          <th scope="col">Quantidade a devolver</th>
                        </tr>
                      </thead>
                      <tbody>
                        {event.items.map((item) => (
                          <tr key={item.materialCode}>
                            <th scope="row">{item.materialCode}</th>
                            <td>{item.description}</td>
                            <td className="quantity">{item.quantity}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </section>
              ))}
            </>
          )}
        </div>
      )}
    </section>
  )
}
