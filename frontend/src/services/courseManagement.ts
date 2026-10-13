import { getCsrf } from './auth'
import { SessionExpiredError } from './events'
import type { Course } from './events'

export type RegisterCourseInput = {
  name: string
  materialCodes: string[]
}

export async function registerCourse(
  input: RegisterCourseInput,
): Promise<Course> {
  const csrf = await getCsrf()

  const response = await fetch('/api/courses', {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(input),
  })

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  if (!response.ok) {
    let message = response.status === 400
      ? 'Confira o nome do curso e os materiais selecionados.'
      : 'Não foi possível confirmar o cadastro. Consulte a lista antes de tentar novamente.'

    if (response.status === 400 || response.status === 409) {
      try {
        const problem: unknown = await response.json()

        if (
          typeof problem === 'object' &&
          problem !== null &&
          'detail' in problem &&
          typeof problem.detail === 'string'
        ) {
          message = problem.detail
        }
      } catch {
        // Mantém a mensagem padrão quando a resposta não contém JSON.
      }
    }

    throw new Error(message)
  }

  return response.json()
}

export async function updateCourseComposition(
  courseId: string,
  materialCodes: string[],
  expectedMaterialCodes: string[],
): Promise<Course> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/courses/${encodeURIComponent(courseId)}/composition`,
    {
      method: 'PUT',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify({ materialCodes, expectedMaterialCodes }),
    },
  )

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  if (!response.ok) {
    let message = 'Não foi possível confirmar a alteração. Consulte o curso antes de tentar novamente.'

    if (response.status === 400) {
      message = 'Confira os materiais selecionados.'
    } else if (response.status === 404) {
      message = 'Curso não encontrado. Atualize a lista.'
    } else if (response.status === 409) {
      message = 'A composição ou a situação do curso mudou. Atualize a lista.'
    }

    if ([400, 404, 409].includes(response.status)) {
      try {
        const problem: unknown = await response.json()

        if (
          typeof problem === 'object' &&
          problem !== null &&
          'detail' in problem &&
          typeof problem.detail === 'string'
        ) {
          message = problem.detail
        }
      } catch {
        // Mantém a mensagem correspondente ao status HTTP.
      }
    }

    throw new Error(message)
  }

  return response.json()
}

export async function deactivateCourse(courseId: string): Promise<void> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/courses/${encodeURIComponent(courseId)}/deactivate`,
    {
      method: 'POST',
      credentials: 'include',
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  if (!response.ok) {
    let message = 'Não foi possível confirmar a inativação. Atualize a lista antes de tentar novamente.'

    if (response.status === 404) {
      message = 'Curso não encontrado. Atualize a lista.'
    } else if (response.status === 409) {
      message = 'O curso já está inativo ou sua situação mudou. Atualize a lista.'
    }

    if ([400, 404, 409].includes(response.status)) {
      try {
        const problem: unknown = await response.json()

        if (
          typeof problem === 'object' &&
          problem !== null &&
          'detail' in problem &&
          typeof problem.detail === 'string'
        ) {
          message = problem.detail
        }
      } catch {
        // Mantém a mensagem correspondente ao status HTTP.
      }
    }

    throw new Error(message)
  }
}

export async function reactivateCourse(courseId: string): Promise<void> {
  const csrf = await getCsrf()

  const response = await fetch(
    `/api/courses/${encodeURIComponent(courseId)}/reactivate`,
    {
      method: 'POST',
      credentials: 'include',
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  if (response.status === 401) {
    throw new SessionExpiredError()
  }

  if (response.status === 403) {
    throw new Error('A verificação de segurança falhou. Atualize a página.')
  }

  if (!response.ok) {
    let message = 'Não foi possível confirmar a reativação. Atualize a lista antes de tentar novamente.'

    if (response.status === 404) {
      message = 'Curso não encontrado. Atualize a lista.'
    } else if (response.status === 409) {
      message = 'O curso já está ativo ou sua situação mudou. Atualize a lista.'
    }

    if ([400, 404, 409].includes(response.status)) {
      try {
        const problem: unknown = await response.json()

        if (
          typeof problem === 'object' &&
          problem !== null &&
          'detail' in problem &&
          typeof problem.detail === 'string'
        ) {
          message = problem.detail
        }
      } catch {
        // Mantém a mensagem correspondente ao status HTTP.
      }
    }

    throw new Error(message)
  }
}
