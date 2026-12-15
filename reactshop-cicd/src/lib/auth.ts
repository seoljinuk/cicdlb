import { createContext, useContext } from 'react'
import type { Member } from '../types/member'

// 로그인 상태를 모든 화면에서 함께 사용하기 위한 값입니다.
export type AuthState = {
  member: Member | null          // 로그인한 회원 (로그인하지 않았으면 null)
  loading: boolean               // 로그인 상태를 확인하는 중인지
  refresh: () => Promise<void>   // 로그인 상태를 서버에서 다시 확인
  logout: () => Promise<void>    // 로그아웃
}

export const AuthContext = createContext<AuthState | null>(null)

// 화면에서 로그인 상태를 꺼내 쓸 때 사용합니다.
export function useAuth(): AuthState {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('AuthProvider 안에서만 사용할 수 있습니다.')
  }
  return auth
}
