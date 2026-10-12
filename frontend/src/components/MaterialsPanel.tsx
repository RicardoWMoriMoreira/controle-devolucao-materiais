import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { listMaterials, SessionExpiredError } from '../services/events'
import type { Material } from '../services/events'
import { registerMaterial, deactivateMaterial, reactivateMaterial } from '../services/materialManagement'
import type { MaterialType } from '../services/materialManagement'
import './MaterialsPanel.css'

type Props = {
  onSessionExpired: () => void
  onBusyChange?: (busy: boolean) => void
  onDirtyChange?: (dirty: boolean) => void
}

type Result = {
  attempt: number
  materials: Material[]
  error: string
}

function normalizeSearch(value: string): string {
  return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
}

export default function MaterialsPanel({
  onSessionExpired,
  onBusyChange,
  onDirtyChange,
}: Props) {
  const [search, setSearch] = useState('')
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<Result | null>(null)
  const [filter, setFilter] = useState<'all' | 'active' | 'inactive'>('all')
  const [code, setCode] = useState('')
  const [description, setDescription] = useState('')
  const [type, setType] = useState<MaterialType>('APOSTILA')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const lock = useRef(false)
  const loading = result?.attempt !== attempt

  useEffect(() => {
    const controller = new AbortController()

    listMaterials(controller.signal)
      .then((materials) => {
        if (!controller.signal.aborted) {
          setResult({ attempt, materials, error: '' })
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
          materials: [],
          error: 'Não foi possível carregar os materiais. Tente atualizar.',
        })
      })

    return () => controller.abort()
  }, [attempt, onSessionExpired])

  function reportDraft(
    nextCode: string,
    nextDescription: string,
    nextType: MaterialType,
  ) {
    onDirtyChange?.(
      nextCode !== ''
        || nextDescription !== ''
        || nextType !== 'APOSTILA',
    )
  }

  function changeCode(value: string) {
    setCode(value)
    reportDraft(value, description, type)
  }

  function changeDescription(value: string) {
    setDescription(value)
    reportDraft(code, value, type)
  }

  function changeType(value: MaterialType) {
    setType(value)
    reportDraft(code, description, value)
  }

  function showError(cause: unknown) {
    if (cause instanceof SessionExpiredError) {
      onSessionExpired()
      return
    }

    setError(
      cause instanceof Error
        ? cause.message
        : 'Falha de comunicação. Atualize a lista antes de tentar novamente.',
    )
  }

  async function handleRegister(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (lock.current || loading) return

    if (!code.trim() || !description.trim() || code.trim().length > 100) {
      setError('Informe a descrição e um código de até 100 caracteres.')
      return
    }

    lock.current = true
    setBusy(true)
    onBusyChange?.(true)
    setError('')
    setNotice('')

    try {
      const material = await registerMaterial({
        code: code.trim(),
        description: description.trim(),
        type,
      })

      setCode('')
      setDescription('')
      setType('APOSTILA')
      onDirtyChange?.(false)
      setNotice(`Material ${material.code} cadastrado. A lista respeita o filtro selecionado.`)
      setAttempt((value) => value + 1)
    } catch (cause) {
      showError(cause)
    } finally {
      lock.current = false
      setBusy(false)
      onBusyChange?.(false)
    }
  }

  async function handleDeactivate(material: Material) {
    if (lock.current || loading || !material.active) return

    lock.current = true
    setBusy(true)
    onBusyChange?.(true)
    setError('')
    setNotice('')

    try {
      await deactivateMaterial(material.code)
      setNotice(`Material ${material.code} inativado. Os registros anteriores foram preservados.`)
      setAttempt((value) => value + 1)
    } catch (cause) {
      showError(cause)
    } finally {
      lock.current = false
      setBusy(false)
      onBusyChange?.(false)
    }
  }

  async function handleReactivate(material: Material) {
    if (lock.current || loading || material.active) return

    lock.current = true
    setBusy(true)
    onBusyChange?.(true)
    setError('')
    setNotice('')

    try {
      await reactivateMaterial(material.code)
      setNotice(`Material ${material.code} reativado. A lista respeita o filtro selecionado.`)
      setAttempt((value) => value + 1)
    } catch (cause) {
      showError(cause)
    } finally {
      lock.current = false
      setBusy(false)
      onBusyChange?.(false)
    }
  }

  const searchedText = normalizeSearch(search.trim())

  const visibleMaterials = (result?.materials ?? []).filter((material) => {
    const matchesStatus = filter === 'all'
      || (filter === 'active' && material.active)
      || (filter === 'inactive' && !material.active)

    const matchesSearch = normalizeSearch(material.code).includes(searchedText)
      || normalizeSearch(material.description).includes(searchedText)

    return matchesStatus && matchesSearch
  })

  return (
    <section className="materials-panel" aria-labelledby="materials-title">
      <h2 id="materials-title">Materiais</h2>
      <p>Cadastre os materiais que poderão compor os cursos.</p>

      <form className="material-form" onSubmit={handleRegister}>
        <fieldset disabled={busy || loading}>
          <legend>Cadastrar material</legend>

          <label htmlFor="material-code">Código</label>
          <input
            id="material-code"
            value={code}
            maxLength={100}
            required
            onChange={(event) => changeCode(event.target.value)}
          />

          <label htmlFor="material-description">Nome / descrição</label>
          <input
            id="material-description"
            value={description}
            required
            onChange={(event) => changeDescription(event.target.value)}
          />

          <label htmlFor="material-type">Tipo</label>
          <select
            id="material-type"
            value={type}
            onChange={(event) => changeType(event.target.value as MaterialType)}
          >
            <option value="APOSTILA">Apostila</option>
            <option value="KIT_ESTOJO">Kit estojo</option>
          </select>

          <button type="submit">
            {busy ? 'Processando...' : 'Cadastrar material'}
          </button>
        </fieldset>
      </form>

      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p className="success-message" role="status">{notice}</p>}

      <div className="materials-controls">
        <div className="material-search-field">
          <label htmlFor="material-search">Pesquisar por código ou descrição</label>
          <input
            id="material-search"
            type="search"
            placeholder="Ex.: PR.0354 ou apostila"
            value={search}
            disabled={busy}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>
        {search.length > 0 && (
          <button
            type="button"
            disabled={busy}
            onClick={() => setSearch('')}
          >
            Limpar pesquisa
          </button>
        )}
        <label htmlFor="material-filter">Situação</label>
        <select
          id="material-filter"
          value={filter}
          disabled={busy}
          onChange={(event) =>
            setFilter(event.target.value as 'all' | 'active' | 'inactive')
          }
        >
          <option value="all">Todos</option>
          <option value="active">Ativos</option>
          <option value="inactive">Inativos</option>
        </select>
        <button
          type="button"
          disabled={busy || loading}
          onClick={() => setAttempt((value) => value + 1)}
        >
          Atualizar materiais
        </button>
      </div>

      {loading ? (
        <p role="status">Carregando materiais...</p>
      ) : result?.error ? (
        <p className="error" role="alert">{result.error}</p>
      ) : visibleMaterials.length === 0 ? (
        <p role="status">Nenhum material encontrado para a pesquisa e a situação selecionadas.</p>
      ) : (
        <div className="events-table-container">
          <table className="events-table">
            <caption>{visibleMaterials.length} material(is) encontrado(s)</caption>
            <thead>
              <tr>
                <th scope="col">Código</th>
                <th scope="col">Nome / descrição</th>
                <th scope="col">Tipo</th>
                <th scope="col">Situação</th>
                <th scope="col">Ação</th>
              </tr>
            </thead>
            <tbody>
              {visibleMaterials.map((material) => (
                <tr key={material.code}>
                  <th scope="row">{material.code}</th>
                  <td>{material.description}</td>
                  <td>
                    {material.type === 'APOSTILA'
                      ? 'Apostila'
                      : material.type === 'KIT_ESTOJO'
                        ? 'Kit estojo'
                        : material.type}
                  </td>
                  <td>{material.active ? 'Ativo' : 'Inativo'}</td>
                  <td>
                    {material.active ? (
                      <button
                        type="button"
                        disabled={busy || loading}
                        aria-label={`Inativar material ${material.code}`}
                        onClick={() => handleDeactivate(material)}
                      >
                        Inativar
                      </button>
                    ) : (
                      <button
                        type="button"
                        disabled={busy || loading}
                        aria-label={`Reativar material ${material.code}`}
                        onClick={() => handleReactivate(material)}
                      >
                        Reativar
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
