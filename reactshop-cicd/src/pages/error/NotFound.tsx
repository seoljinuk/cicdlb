import { Link } from 'react-router-dom'
import { InfoIcon } from '../../components/Icons'

// 없는 상품이나 없는 주소에서 보여 주는 화면입니다.
export function NotFound() {
  return (
    <main className="page page-narrow">
      <div className="page-icon">
        <InfoIcon size={40} />
      </div>
      <h1 className="page-title">찾을 수 없습니다</h1>

      <p className="notice">요청한 페이지나 상품이 없거나, 지금은 볼 수 없습니다.</p>

      <p className="form-footer">
        <Link to="/">홈으로</Link> · <Link to="/products">상품 목록으로</Link>
      </p>
    </main>
  )
}
