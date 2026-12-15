# reactshop 프로젝트 지침

## 프로젝트 정보

- React + TypeScript + Vite 프로젝트입니다. (E:\ai_ax\spring_react\reactshop)
- 개발 서버 : http://localhost:5173
- 백엔드 : Spring Boot (http://localhost:9000), `/api`로 시작하는 요청은 vite.config.ts의 proxy로 전달합니다.

## 화면 스타일 : Notion(노션)

모든 화면은 Notion 스타일로 만듭니다.

- 흰 배경에 진한 회색 글자를 쓰고, 가운데 정렬된 좁은 문서 영역(최대 720px)에 내용을 둡니다.
- 그림자(box-shadow)는 쓰지 않고, 옅은 배경색과 얇은 구분선으로 영역을 나눕니다.
- 모서리 둥글기는 작게(4px) 합니다.
- 색과 글꼴은 `src/App.css`의 CSS 변수를 사용합니다.

| 변수 | 라이트 | 다크 | 용도 |
|---|---|---|---|
| `--notion-bg` | #ffffff | #191919 | 배경 |
| `--notion-text` | #37352f | rgba(255,255,255,0.81) | 글자 |
| `--notion-text-light` | #787774 | rgba(255,255,255,0.46) | 보조 글자 |
| `--notion-line` | rgba(55,53,47,0.09) | rgba(255,255,255,0.094) | 구분선, 테두리 |
| `--notion-hover` | rgba(55,53,47,0.06) | rgba(255,255,255,0.055) | 마우스를 올렸을 때 배경 |
| `--notion-callout` | #f1f1ef | #252525 | 콜아웃 배경 |
| `--notion-radius` | 4px | 4px | 모서리 둥글기 |
| `--notion-tag` | rgba(55,53,47,0.06) | rgba(255,255,255,0.055) | 태그 배경 |

- 공통 클래스를 사용합니다.
  - `page` : 페이지 전체 (가운데 정렬된 문서 영역)
  - `page-icon`, `page-title` : 페이지 위쪽의 이모지 아이콘과 큰 제목
  - `section-title` : 아래쪽에 얇은 구분선이 있는 소제목
  - `callout`, `callout-icon` : 아이콘 + 옅은 회색 배경의 안내 상자
  - `tag-list`, `tag` : 옅은 회색 배경과 얇은 테두리의 태그
  - `notice`, `notice error` : 불러오는 중, 오류 안내
## 아이콘과 색 : 차분하게

- 이모지(🛍️, 👋 등)는 쓰지 않습니다.
- 아이콘은 `src/components/Icons.tsx`의 가는 선 단색 SVG 아이콘을 사용합니다.
  - 선 두께 1.5, 색은 `currentColor` (보통 `--notion-text-light`)
  - 새 아이콘이 필요하면 같은 형식으로 Icons.tsx에 추가합니다.
- 화려한 색은 쓰지 않습니다. 회색 계열을 기본으로 하고, 강조가 꼭 필요할 때만 한 가지 색을 옅게 씁니다.
- 오류 문구만 붉은색(#d44c47)을 씁니다.

## 동작

- 버튼과 목록은 마우스를 올리면 `--notion-hover` 배경으로 바뀌게 합니다.
- 운영 체제의 다크 모드(`prefers-color-scheme: dark`)에서도 같은 변수로 동작하게 합니다.

## 화면 글자

- 화면에 "AI"라는 글자를 표시하지 않습니다. (예 : "AI 쇼핑몰" → "쇼핑몰")
