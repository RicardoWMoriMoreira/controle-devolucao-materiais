export type ReturnStatus =
  | 'NAO_ENTREGUE'
  | 'ENTREGUE'
  | 'SEM_MATERIAIS_A_DEVOLVER'

export type EventItem = {
  materialCode: string
  receivedQuantity: number
  distributedQuantity: number
  returnQuantity: number
}

export type CourseEvent = {
  number: string
  courseId: string
  returnStatus: ReturnStatus
  items: EventItem[]
}

export type Course = {
  id: string
  name: string
  materialCodes: string[]
  active: boolean
}

export class SessionExpiredError extends Error {
  constructor() {
    super('Sua sessao expirou. Entre novamente.')
    this.name = 'SessionExpiredError'
  }
}

async function getJson<T>(
  path: string,
  signal?: AbortSignal,
): Promise<T> {
  const response = await fetch(`/api${path}`, {
    credentials: 'include',
    cache: 'no-store',
    signal,
  })

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (!response.ok) {
    throw new Error('Nao foi possivel carregar os dados. Tente novamente.')
  }

  return response.json()
}

export function listEvents(
  status: ReturnStatus | '',
  signal?: AbortSignal,
): Promise<CourseEvent[]> {
  const query = status
    ? `?${new URLSearchParams({ status })}`
    : ''

  return getJson<CourseEvent[]>(`/events${query}`, signal)
}

export function listCourses(signal?: AbortSignal): Promise<Course[]> {
  return getJson<Course[]>('/courses', signal)
}

export type Material = {
  code: string
  description: string
  type: string
  active: boolean
}

export function listMaterials(signal?: AbortSignal): Promise<Material[]> {
  return getJson<Material[]>('/materials', signal)
}
