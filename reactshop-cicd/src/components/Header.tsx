import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../lib/auth'
import { BagIcon } from './Icons'

// 모든 화면의 위쪽에 보이는 메뉴입니다.
// 항상 : 상품
// 로그인하지 않았을 때 : 로그인, 회원 가입
// 로그인하였을 때 : 장바구니, 주문 내역, (관리자) 주문 관리, 이름, 로그아웃
export function Header() {
  const { member, loading, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/members/login?logout')
  }

  return (
    <header className="topbar">
      <Link to="/" className="topbar-home">
        <BagIcon size={20} />
        <span>쇼핑몰</span>
      </Link>

      {/* 로그인 상태를 확인하는 동안에는 메뉴를 보여 주지 않습니다. */}
      {!loading && (
        <nav className="topbar-menu">
          <Link to="/products" className="topbar-item">상품</Link>
          {member ? (
            <>
              <Link to="/cart" className="topbar-item">장바구니</Link>
              <Link to="/orders" className="topbar-item">주문 내역</Link>
              {/* 관리자에게만 보입니다. */}
              {member.role === 'ADMIN' && <Link to="/admin/orders" className="topbar-item">주문 관리</Link>}
              <span className="topbar-name">{member.name} 님</span>
              <button type="button" className="topbar-item" onClick={handleLogout}>
                로그아웃
              </button>
            </>
          ) : (
            <>
              <Link to="/members/login" className="topbar-item">로그인</Link>
              <Link to="/members/join" className="topbar-item">회원 가입</Link>
            </>
          )}
        </nav>
      )}
    </header>
  )
}
