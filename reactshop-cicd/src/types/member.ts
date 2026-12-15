// Spring Boot의 /api/members/me가 보내 주는 로그인한 회원 정보입니다.
export type Member = {
  memberId: number
  email: string
  name: string
  role: 'USER' | 'ADMIN'
}
