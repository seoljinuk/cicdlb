import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { ApiError, getJson, postForm } from '../lib/api'
import { AuthContext } from '../lib/auth'
import type { Member } from '../types/member'

// GET /api/members/me : 200이면 로그인한 회원, 401이면 로그인하지 않은 상태(null)입니다.
async function loadMember(): Promise<Member | null> {
  try {
    return await getJson<Member>('/api/members/me')
  } catch (err) {
    if (!(err instanceof ApiError) || err.status !== 401) {
      console.error(err)
    }
    return null
  }
}

// 로그인 상태를 관리하고, 아래에 있는 모든 화면에 전달합니다.
export function AuthProvider({ children }: { children: ReactNode }) {
  const [member, setMember] = useState<Member | null>(null)
  const [loading, setLoading] = useState(true)

  // 로그인 상태를 서버에서 다시 확인합니다. (로그인한 다음에 사용)
  const refresh = useCallback(async () => {
    setMember(await loadMember())
    setLoading(false)
  }, [])

  // POST /api/members/logout
  const logout = useCallback(async () => {
    await postForm('/api/members/logout', {})
    setMember(null)
  }, [])

  // 화면이 처음 열릴 때 로그인 상태를 확인합니다.
  // 이때 서버가 CSRF 토큰 쿠키(XSRF-TOKEN)도 함께 보내 줍니다.
  useEffect(() => {
    loadMember().then((found) => {
      setMember(found)
      setLoading(false)
    })
  }, [])

  return (
    <AuthContext.Provider value={{ member, loading, refresh, logout }}>
      {children}
    </AuthContext.Provider>
  )
}
