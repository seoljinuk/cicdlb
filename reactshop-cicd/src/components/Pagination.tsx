// 목록 아래의 페이지 번호입니다. 주문 목록과 주문 관리 화면에서 함께 사용합니다.
type PaginationProps = {
  page: number                       // 현재 페이지 (1부터 시작)
  totalPages: number
  onChange: (page: number) => void   // 번호를 눌렀을 때
}

// 한 번에 보여 줄 페이지 번호 목록을 만듭니다. (최대 10개)
function pageNumbers(page: number, totalPages: number): number[] {
  const start = Math.max(1, Math.min(page - 4, totalPages - 9))
  const end = Math.min(totalPages, start + 9)
  const numbers: number[] = []
  for (let i = start; i <= end; i++) {
    numbers.push(i)
  }
  return numbers
}

export function Pagination({ page, totalPages, onChange }: PaginationProps) {
  if (totalPages <= 1) {
    return null
  }
  return (
    <nav className="pagination">
      <button type="button" className="page-button" disabled={page <= 1} onClick={() => onChange(page - 1)}>
        이전
      </button>
      {pageNumbers(page, totalPages).map((number) => (
        <button key={number} type="button"
          className={number === page ? 'page-button is-active' : 'page-button'}
          onClick={() => onChange(number)}>
          {number}
        </button>
      ))}
      <button type="button" className="page-button" disabled={page >= totalPages} onClick={() => onChange(page + 1)}>
        다음
      </button>
    </nav>
  )
}
