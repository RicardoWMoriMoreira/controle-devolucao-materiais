import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { CourseEvent } from '../services/events'
import { SessionExpiredError } from '../services/events'
import { correctEventQuantities } from '../services/eventCorrections'

type Props = {
  event: CourseEvent
  materialCode: string
  materialDescription?: string
  onSaved: (event: CourseEvent) => void
  onCancel: () => void
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
  onDirtyChange?: (dirty: boolean) => void
}

export default function EventCorrectionForm({
  event,
  materialCode,
  materialDescription,
  onSaved,
  onCancel,
  onSessionExpired,
  onBusyChange,
  onDirtyChange,
}: Props) {
  const item = event.items.find((value) => value.materialCode === materialCode)
  const [received, setReceived] = useState(
    String(item?.receivedQuantity ?? ''),
  )
  const [distributed, setDistributed] = useState(
    String(item?.distributedQuantity ?? ''),
  )
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const lock = useRef(false)
  const [originalReceived] = useState(String(item?.receivedQuantity ?? ''))
  const [originalDistributed] = useState(String(item?.distributedQuantity ?? ''))

  const dirty = received !== originalReceived
    || distributed !== originalDistributed

  function changeReceived(value: string) {
    setReceived(value)
    onDirtyChange?.(
      value !== originalReceived
        || distributed !== originalDistributed,
    )
  }

  function changeDistributed(value: string) {
    setDistributed(value)
    onDirtyChange?.(
      received !== originalReceived
        || value !== originalDistributed,
    )
  }

  function handleCancel() {
    if (lock.current) return

    if (dirty && !window.confirm(
      'Há alterações não salvas. Deseja descartá-las?',
    )) return

    onDirtyChange?.(false)
    onCancel()
  }

  const receivedNumber = Number(received)
  const distributedNumber = Number(distributed)
  const valid = received.trim() !== ''
    && distributed.trim() !== ''
    && Number.isInteger(receivedNumber)
    && Number.isInteger(distributedNumber)
    && receivedNumber >= 0
    && receivedNumber <= 2147483647
    && distributedNumber >= 0
    && distributedNumber <= receivedNumber

  async function handleSubmit(submitEvent: FormEvent<HTMLFormElement>) {
    submitEvent.preventDefault()
    if (lock.current) return

    if (!valid) {
      setError(
        'Informe inteiros não negativos. A entrega aos alunos não pode superar o recebido.',
      )
      return
    }

    lock.current = true
    setSaving(true)
    onBusyChange?.(true)
    setError('')

    try {
      const updated = await correctEventQuantities(
        event.number,
        materialCode,
        {
          receivedQuantity: receivedNumber,
          distributedQuantity: distributedNumber,
          expectedReceivedQuantity: Number(originalReceived),
          expectedDistributedQuantity: Number(originalDistributed),
        },
      )
      onDirtyChange?.(false)
      onSaved(updated)
    } catch (cause) {
      if (cause instanceof SessionExpiredError) {
        onSessionExpired()
        return
      }

      setError(
        cause instanceof Error
          ? cause.message
          : 'Falha de comunicação. Consulte o evento antes de tentar novamente.',
      )
    } finally {
      lock.current = false
      setSaving(false)
      onBusyChange?.(false)
    }
  }

  return (
    <section className="registration" aria-labelledby="correction-title">
      <h3 id="correction-title">Corrigir quantidades</h3>
      <p>
        Evento <strong>{event.number}</strong> · Material <strong>{materialCode}</strong>
        <span className="event-material-description">
          {materialDescription ?? 'Descrição indisponível'}
        </span>
      </p>
      <form onSubmit={handleSubmit}>
        <fieldset disabled={saving}>
          <legend className="visually-hidden">Quantidades corrigidas</legend>
          <div className="registration-fields">
            <div>
              <label htmlFor="correction-received">Recebido</label>
              <input
                id="correction-received"
                type="number"
                min="0"
                max="2147483647"
                step="1"
                required
                autoFocus
                value={received}
                onChange={(change) => changeReceived(change.target.value)}
              />
            </div>
            <div>
              <label htmlFor="correction-distributed">Entregue aos alunos</label>
              <input
                id="correction-distributed"
                type="number"
                min="0"
                max={valid ? receivedNumber : 2147483647}
                step="1"
                required
                value={distributed}
                onChange={(change) => changeDistributed(change.target.value)}
              />
            </div>
          </div>

          <p>
            A devolver (prévia): <strong>{valid ? receivedNumber - distributedNumber : '—'}</strong>
          </p>
          {error && <p className="error" role="alert">{error}</p>}

          <button type="submit">
            {saving ? 'Salvando...' : 'Salvar correção'}
          </button>
          <button type="button" onClick={handleCancel}>
            Cancelar
          </button>
        </fieldset>
      </form>
    </section>
  )
}
