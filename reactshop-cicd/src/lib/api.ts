// 서버(Spring Boot)에 요청을 보내는 공통 함수입니다.
// 모든 요청은 vite.config.ts의 proxy를 거쳐 http://localhost:9000 으로 전달됩니다.

// 서버가 오류 상태 코드(400, 401, 409 등)를 보냈을 때 사용하는 예외입니다.
export class ApiError extends Error {
  status: number
  body: unknown

  constructor(status: number, body: unknown) {
    super(`서버 오류 (${status})`)
    this.status = status
    this.body = body
  }
}

// 쿠키에서 값을 읽습니다.
function readCookie(name: string): string | null {
  const found = document.cookie
    .split('; ')
    .find((item) => item.startsWith(`${name}=`))
  return found ? decodeURIComponent(found.substring(name.length + 1)) : null
}

// CSRF 토큰을 읽습니다.
// 로그인, 로그아웃을 하면 토큰이 지워지므로, 없으면 GET 요청을 한 번 보내 새 토큰을 받습니다.
async function csrfToken(): Promise<string | null> {
  let token = readCookie('XSRF-TOKEN')
  if (!token) {
    await fetch('/api/members/me', { credentials: 'same-origin' })
    token = readCookie('XSRF-TOKEN')
  }
  return token
}

// 기본 요청 함수입니다.
// GET이 아닌 요청에는 CSRF 토큰(쿠키 XSRF-TOKEN)을 요청 헤더(X-XSRF-TOKEN)에 넣습니다.
export async function apiFetch(path: string, options: RequestInit = {}): Promise<Response> {
  const method = (options.method ?? 'GET').toUpperCase()
  const headers = new Headers(options.headers)

  if (method !== 'GET' && method !== 'HEAD') {
    const token = await csrfToken()
    if (token) {
      headers.set('X-XSRF-TOKEN', token)
    }
  }

  return fetch(path, { ...options, method, headers, credentials: 'same-origin' })
}

// 응답 본문을 JSON으로 읽습니다. 본문이 없거나 JSON이 아니면 null을 돌려줍니다.
async function readBody(res: Response): Promise<unknown> {
  const text = await res.text()
  if (!text) {
    return null
  }
  try {
    return JSON.parse(text)
  } catch {
    return text
  }
}

// 성공(200번대)이 아니면 ApiError를 던집니다.
async function handle<T>(res: Response): Promise<T> {
  const body = await readBody(res)
  if (!res.ok) {
    throw new ApiError(res.status, body)
  }
  return body as T
}

// GET 요청 : 결과를 JSON으로 받습니다.
export async function getJson<T>(path: string): Promise<T> {
  return handle<T>(await apiFetch(path))
}

// POST 요청 : 값을 JSON으로 보냅니다. (예 : 회원 가입)
export async function postJson<T>(path: string, data: unknown): Promise<T> {
  const res = await apiFetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  return handle<T>(res)
}

// POST 요청 : 값을 form 형식으로 보냅니다. (예 : 로그인)
export async function postForm<T>(path: string, data: Record<string, string>): Promise<T> {
  const res = await apiFetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(data),
  })
  return handle<T>(res)
}

// PATCH 요청 : 값을 JSON으로 보냅니다. (예 : 장바구니 수량 변경)
export async function patchJson<T>(path: string, data: unknown): Promise<T> {
  const res = await apiFetch(path, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  return handle<T>(res)
}

// DELETE 요청 : 결과를 JSON으로 받습니다. (예 : 장바구니 삭제)
export async function deleteJson<T>(path: string): Promise<T> {
  return handle<T>(await apiFetch(path, { method: 'DELETE' }))
}

// 오류에서 서버가 보낸 안내 문구({"message": "..."})를 꺼냅니다. 없으면 fallback을 돌려줍니다.
export function errorMessage(err: unknown, fallback: string): string {
  if (err instanceof ApiError && err.body && typeof err.body === 'object') {
    const message = (err.body as Record<string, unknown>).message
    if (typeof message === 'string') {
      return message
    }
  }
  return fallback
}
