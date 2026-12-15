import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useSearchParams } from 'react-router-dom'
import { LockIcon } from '../../components/Icons'
import { ApiError, postForm } from '../../lib/api'
import { useAuth } from '../../lib/auth'

// 로그인 화면에서 입력하는 값입니다.
type LoginForm = {
  email: string
  password: string
}

// 로그인에 실패했을 때 보여 주는 문구입니다. (서버가 보낸 문구가 없을 때 사용)
const LOGIN_FAIL = '이메일 또는 비밀번호가 올바르지 않습니다.'

// 서버가 보낸 오류 본문에서 message를 꺼냅니다.
function toMessage(body: unknown): string {
  if (body && typeof body === 'object') {
    const message = (body as Record<string, unknown>).message
    if (typeof message === 'string') {
      return message
    }
  }
  return LOGIN_FAIL
}

// 로그인 화면입니다.
export function Login() {
  const { member, refresh } = useAuth()
  const location = useLocation()
  const [searchParams] = useSearchParams()

  const [form, setForm] = useState<LoginForm>({ email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // 로그인이 필요한 화면에서 넘어왔으면, 로그인한 다음에 그 화면으로 돌아갑니다.
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  // 주소의 ?joined, ?logout에 따라 안내 문구를 보여 줍니다.
  const notice = searchParams.has('joined')
    ? '회원 가입이 완료되었습니다. 로그인해 주세요.'
    : searchParams.has('logout')
      ? '로그아웃되었습니다.'
      : ''

  // 이미 로그인하였으면 원래 화면(또는 첫 화면)으로 이동합니다.
  if (member) {
    return <Navigate to={from} replace />
  }

  // 입력한 값을 저장합니다.
  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    const { name, value } = event.target
    setForm((prev) => ({ ...prev, [name]: value }))
  }

  // [로그인] : POST /api/members/login (form 형식)
  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')

    try {
      await postForm('/api/members/login', form)
      // 200 : 로그인 상태를 다시 확인합니다. member가 생기면 위의 Navigate로 이동합니다.
      await refresh()
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setError(toMessage(err.body))
      } else {
        setError('로그인을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.')
      }
      // 실패하면 비밀번호 칸만 비웁니다.
      setForm((prev) => ({ ...prev, password: '' }))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="page page-narrow">
      <div className="page-icon">
        <LockIcon size={40} />
      </div>
      <h1 className="page-title">로그인</h1>

      {notice && !error && <p className="form-message">{notice}</p>}
      {error && <p className="form-message is-error">{error}</p>}

      <form className="form" onSubmit={handleSubmit} noValidate>
        <div className="field">
          <label htmlFor="email" className="field-label">이메일</label>
          <input
            id="email"
            name="email"
            type="email"
            className="field-input"
            value={form.email}
            autoComplete="email"
            onChange={handleChange}
          />
        </div>

        <div className="field">
          <label htmlFor="password" className="field-label">비밀번호</label>
          <input
            id="password"
            name="password"
            type="password"
            className="field-input"
            value={form.password}
            autoComplete="current-password"
            onChange={handleChange}
          />
        </div>

        <button type="submit" className="button-primary" disabled={submitting}>
          {submitting ? '처리 중...' : '로그인'}
        </button>
      </form>

      <p className="form-footer">
        아직 회원이 아니신가요? <Link to="/members/join">회원 가입</Link>
      </p>
    </main>
  )
}
