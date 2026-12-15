import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { UserIcon } from '../../components/Icons'
import { ApiError, postJson } from '../../lib/api'

// 회원 가입 화면에서 입력하는 값입니다. 이름은 Spring Boot의 MemberJoinForm과 같습니다.
type JoinForm = {
  email: string
  password: string
  passwordConfirm: string
  name: string
  phone: string
}

// 항목별 오류 문구입니다. 예 : { email: '이메일을 입력해 주세요.' }
type FieldErrors = Partial<Record<keyof JoinForm, string>>

const EMPTY_FORM: JoinForm = {
  email: '',
  password: '',
  passwordConfirm: '',
  name: '',
  phone: '',
}

// 화면에 보여 줄 입력 칸 목록입니다.
const FIELDS: {
  name: keyof JoinForm
  label: string
  type: string
  placeholder?: string
  autoComplete: string
}[] = [
  { name: 'email', label: '이메일', type: 'email', autoComplete: 'email' },
  { name: 'password', label: '비밀번호', type: 'password', placeholder: '8자 이상 20자 이하', autoComplete: 'new-password' },
  { name: 'passwordConfirm', label: '비밀번호 확인', type: 'password', autoComplete: 'new-password' },
  { name: 'name', label: '이름', type: 'text', autoComplete: 'name' },
  { name: 'phone', label: '전화번호 (선택)', type: 'tel', placeholder: '010-1234-5678', autoComplete: 'tel' },
]

// 서버가 보낸 오류 본문에서 입력 칸의 오류 문구만 골라냅니다.
function toFieldErrors(body: unknown): FieldErrors {
  const errors: FieldErrors = {}
  if (body && typeof body === 'object') {
    for (const field of FIELDS) {
      const message = (body as Record<string, unknown>)[field.name]
      if (typeof message === 'string') {
        errors[field.name] = message
      }
    }
  }
  return errors
}

// 회원 가입 화면입니다.
export function Join() {
  const navigate = useNavigate()
  const [form, setForm] = useState<JoinForm>(EMPTY_FORM)
  const [errors, setErrors] = useState<FieldErrors>({})
  const [message, setMessage] = useState('')            // 입력 칸과 관계없는 오류 문구
  const [submitting, setSubmitting] = useState(false)   // 가입 요청을 보내는 중인지

  // 입력한 값을 저장합니다.
  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    const { name, value } = event.target
    setForm((prev) => ({ ...prev, [name]: value }))
  }

  // [가입하기] : POST /api/members/join
  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setErrors({})
    setMessage('')

    try {
      await postJson('/api/members/join', form)
      // 201 : 로그인 화면으로 이동하여 가입 완료 문구를 보여 줍니다.
      navigate('/members/login?joined')
    } catch (err) {
      const fieldErrors = err instanceof ApiError ? toFieldErrors(err.body) : {}
      if (Object.keys(fieldErrors).length > 0) {
        // 400(입력 값 오류), 409(이메일 중복) : 입력 칸 아래에 오류 문구를 보여 줍니다.
        setErrors(fieldErrors)
      } else {
        setMessage('회원 가입을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="page page-narrow">
      <div className="page-icon">
        <UserIcon size={40} />
      </div>
      <h1 className="page-title">회원 가입</h1>

      {message && <p className="form-message">{message}</p>}

      <form className="form" onSubmit={handleSubmit} noValidate>
        {FIELDS.map((field) => (
          <div key={field.name} className="field">
            <label htmlFor={field.name} className="field-label">
              {field.label}
            </label>
            <input
              id={field.name}
              name={field.name}
              type={field.type}
              className={errors[field.name] ? 'field-input has-error' : 'field-input'}
              value={form[field.name]}
              placeholder={field.placeholder}
              autoComplete={field.autoComplete}
              onChange={handleChange}
            />
            {errors[field.name] && <p className="field-error">{errors[field.name]}</p>}
          </div>
        ))}

        {/* 요청을 보내는 동안에는 다시 누를 수 없게 하여 두 번 가입되는 것을 막습니다. */}
        <button type="submit" className="button-primary" disabled={submitting}>
          {submitting ? '처리 중...' : '가입하기'}
        </button>
      </form>

      <p className="form-footer">
        이미 회원이신가요? <Link to="/members/login">로그인</Link>
      </p>
    </main>
  )
}
