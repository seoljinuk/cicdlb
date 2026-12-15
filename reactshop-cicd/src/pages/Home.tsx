import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { BagIcon, InfoIcon } from '../components/Icons'

// Spring Boot의 /api/home이 보내 주는 데이터의 모양입니다.
type HomeData = {
  message: string
  categories: string[]
}

// 홈페이지(첫 화면)입니다.
export function Home() {
  // 서버에서 받은 홈페이지 데이터
  const [home, setHome] = useState<HomeData | null>(null)
  // 오류 메시지
  const [error, setError] = useState('')

  // 화면이 처음 나타날 때 한 번만 서버에 요청합니다.
  useEffect(() => {
    // vite.config.ts의 proxy 설정으로 http://localhost:9000/api/home에 전달됩니다.
    fetch('/api/home')
      .then((res) => {
        if (!res.ok) {
          throw new Error(`서버 오류 (${res.status})`)
        }
        return res.json()
      })
      .then((data: HomeData) => setHome(data))
      .catch((err: Error) => setError(err.message))
  }, [])

  if (error) {
    return <p className="page notice error">홈 정보를 불러오지 못했습니다. {error}</p>
  }

  if (!home) {
    return <p className="page notice">불러오는 중...</p>
  }

  return (
    <main className="page">
      <div className="page-icon">
        <BagIcon size={40} />
      </div>
      <h1 className="page-title">쇼핑몰</h1>

      <div className="callout">
        <span className="callout-icon">
          <InfoIcon />
        </span>
        <span>{home.message}</span>
      </div>

      <h2 className="section-title">카테고리</h2>
      <ul className="tag-list">
        {home.categories.map((item) => (
          <li key={item}>
            {/* 누르면 해당 카테고리의 상품 목록으로 이동합니다. */}
            <Link to={`/products?category=${encodeURIComponent(item)}`} className="tag">
              {item}
            </Link>
          </li>
        ))}
      </ul>

      <p className="form-footer">
        <Link to="/products">상품 보러 가기</Link>
      </p>
    </main>
  )
}
