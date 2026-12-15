-- ============================================================
-- AI 쇼핑몰 통합 서비스 샘플 상품 데이터 (50개)
-- 데이터베이스 : Oracle Database 21c XE (XEPDB1)
-- 접속 계정     : sqlid
-- 파일 인코딩   : UTF-8
--
-- 한 번만 실행합니다. 여러 번 실행하면 같은 상품이 중복되어 저장됩니다.
-- 품절 상품(stock = 0) 2개, 판매 중지 상품(STOP) 1개가 포함되어 있습니다.
-- ============================================================


-- 가전 (10개)
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('미니 전기밥솥 3인용', '가전', 59000, 30,
        '1~3인 가구에 알맞은 작은 크기의 전기밥솥입니다. 취사 시간이 짧고 내솥이 가벼워 설거지가 쉽습니다. 좁은 주방이나 원룸에서 사용하기 좋습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('저소음 탁상용 선풍기', '가전', 32000, 50,
        '수면 중에도 거슬리지 않는 조용한 바람을 내는 작은 선풍기입니다. 책상이나 침대 옆에 두기 좋고 USB 전원으로 사용할 수 있습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('무선 핸디 청소기', '가전', 89000, 25,
        '선이 없어 자동차와 좁은 틈까지 간편하게 청소할 수 있습니다. 무게가 가벼워 한 손으로 들 수 있고 먼지통은 물로 씻을 수 있습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('1인용 미니 냉장고 48L', '가전', 149000, 12,
        '소음이 적고 전기를 적게 쓰는 소형 냉장고입니다. 침실이나 사무실에 두고 음료와 화장품을 보관하기에 알맞습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('에어프라이어 4L', '가전', 79000, 40,
        '기름 없이 바삭하게 조리하는 에어프라이어입니다. 바스켓을 분리해서 씻을 수 있으며 냉동식품과 고기 요리에 편리합니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('초음파 가습기 2L', '가전', 39000, 35,
        '건조한 겨울철에 쓰기 좋은 가습기입니다. 물을 위에서 부을 수 있어 간편하고 은은한 무드등 기능이 있습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('전기 주전자 1.7L', '가전', 29000, 60,
        '물을 빠르게 끓이는 전기 주전자입니다. 물이 끓으면 자동으로 전원이 꺼져 안전하고 내부는 스테인리스로 되어 있습니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('원룸용 소형 세탁기 3kg', '가전', 189000, 8,
        '공간이 좁은 자취방에 설치하기 좋은 소형 세탁기입니다. 속옷과 아기 옷을 따로 세탁하기에 알맞으며 작동 소리가 조용합니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('블루투스 스피커', '가전', 45000, 45,
        '작지만 소리가 풍부한 휴대용 스피커입니다. 생활 방수가 되어 야외와 욕실에서도 사용할 수 있고 최대 12시간 재생됩니다.',
        '/images/appliance.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('공기청정기 10평형', '가전', 129000, 0,
        '미세 먼지와 생활 냄새를 줄여 주는 공기청정기입니다. 수면 모드에서는 소음이 거의 없으며 필터 교체 시기를 알려 줍니다.',
        '/images/appliance.svg', 'SALE');

-- 캠핑 (10개)
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('접이식 캠핑 의자', '캠핑', 39000, 20,
        '가볍게 접어 가방에 넣을 수 있는 캠핑 의자입니다. 120kg까지 견디며 컵을 놓는 주머니가 있어 낚시와 야외 공연에도 좋습니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('원터치 텐트 3인용', '캠핑', 89000, 15,
        '던지면 펼쳐지는 간편한 텐트입니다. 설치가 어려운 초보자에게 알맞고 앞뒤로 창이 있어 바람이 잘 통합니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('경량 침낭 봄가을용', '캠핑', 49000, 30,
        '봄과 가을에 쓰기 좋은 가벼운 침낭입니다. 작게 말아 배낭에 넣을 수 있고 안감이 부드러워 편안합니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('접이식 캠핑 테이블', '캠핑', 45000, 22,
        '높이를 두 단계로 조절할 수 있는 알루미늄 테이블입니다. 가볍고 녹이 슬지 않으며 네 명이 식사하기에 알맞습니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('LED 캠핑 랜턴', '캠핑', 27000, 70,
        '밝기를 세 단계로 조절하는 충전식 랜턴입니다. 걸이가 있어 텐트 천장에 매달 수 있고 정전이 되었을 때에도 유용합니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('휴대용 가스버너', '캠핑', 35000, 28,
        '바람막이가 있어 야외에서도 불꽃이 잘 꺼지지 않는 버너입니다. 전용 가방이 있어 가지고 다니기 편합니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('캠핑 식기 4인 세트', '캠핑', 33000, 26,
        '접시와 그릇, 컵을 하나로 겹쳐 보관하는 스테인리스 식기입니다. 가볍고 잘 깨지지 않아 아이와 함께하는 가족 캠핑에 좋습니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('보냉 아이스박스 20L', '캠핑', 42000, 18,
        '얼음을 넣으면 하루 동안 시원함이 유지되는 아이스박스입니다. 음료와 고기를 신선하게 보관할 수 있습니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('방수 돗자리 대형', '캠핑', 19000, 80,
        '바닥의 습기를 막아 주는 넓은 돗자리입니다. 여섯 명이 앉을 수 있고 접으면 손가방 크기가 되어 한강 나들이에 좋습니다.',
        '/images/camping.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('휴대용 화로대', '캠핑', 55000, 0,
        '장작을 올려 불멍을 즐길 수 있는 접이식 화로대입니다. 땅이 그을리지 않도록 받침이 있고 고기를 구울 때에도 사용합니다.',
        '/images/camping.svg', 'SALE');

-- 의류 (10개)
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('기본 면 반팔 티셔츠', '의류', 15000, 120,
        '부드러운 면으로 만든 기본 반팔 티셔츠입니다. 여러 번 세탁해도 늘어나지 않고 어떤 옷에나 잘 어울립니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('여름용 린넨 셔츠', '의류', 39000, 40,
        '바람이 잘 통하는 시원한 린넨 셔츠입니다. 땀이 빨리 말라 더운 여름의 출근복과 여행복으로 좋습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('경량 패딩 조끼', '의류', 49000, 35,
        '가볍고 따뜻해서 겉옷 안에 입기 좋은 조끼입니다. 작게 접어 주머니에 넣을 수 있어 환절기에 유용합니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('방수 바람막이 재킷', '의류', 69000, 30,
        '가벼운 비와 바람을 막아 주는 재킷입니다. 등산과 자전거 등 야외 활동에 알맞고 모자를 숨길 수 있습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('기모 후드 티셔츠', '의류', 35000, 50,
        '안쪽이 포근한 기모로 된 후드 티셔츠입니다. 넉넉한 크기라 편하게 입을 수 있어 겨울 실내복으로도 좋습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('편한 조거 바지', '의류', 29000, 60,
        '허리가 고무줄로 되어 있어 오래 앉아 있어도 편한 바지입니다. 가벼운 운동과 집에서 쉴 때 입기 좋습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('캐시미어 혼방 머플러', '의류', 32000, 25,
        '촉감이 부드럽고 따뜻한 머플러입니다. 색이 차분해서 부모님 선물로도 알맞습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('발열 내의 세트', '의류', 27000, 45,
        '얇지만 따뜻한 겨울용 내의 상하 세트입니다. 몸에 잘 맞아 겉옷을 입어도 부해 보이지 않습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('러닝화', '의류', 79000, 33,
        '바닥이 푹신해서 무릎에 부담이 적은 운동화입니다. 통풍이 잘되고 가벼워 달리기와 산책에 좋습니다.',
        '/images/clothes.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('발목 양말 10켤레', '의류', 12000, 150,
        '땀을 잘 흡수하는 면 양말 10켤레 묶음입니다. 뒤꿈치가 두꺼워 오래 신을 수 있습니다.',
        '/images/clothes.svg', 'SALE');

-- 식품 (10개)
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('유기농 현미 4kg', '식품', 24000, 60,
        '농약을 쓰지 않고 키운 현미입니다. 식이섬유가 많아 건강을 생각하는 식단에 좋고 백미와 섞어 먹기 좋습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('제주 감귤 3kg', '식품', 19000, 40,
        '제주도에서 자란 새콤달콤한 감귤입니다. 껍질이 얇아 까기 쉽고 아이들 간식으로 알맞습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('아메리카노 캡슐 커피 30개', '식품', 18000, 90,
        '고소하고 진한 맛의 캡슐 커피입니다. 바쁜 아침에 빠르게 커피를 마시고 싶은 분에게 좋습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('견과류 한 봉지 30입', '식품', 25000, 70,
        '아몬드와 호두, 캐슈너트를 하루에 한 봉지씩 먹기 좋게 나누었습니다. 출출할 때 먹는 건강한 간식입니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('냉동 손만두 1kg', '식품', 13000, 55,
        '고기와 채소를 가득 넣은 만두입니다. 찌거나 구워서 간편하게 먹을 수 있어 자취생의 한 끼 식사로 좋습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('즉석 미역국 6개', '식품', 12000, 80,
        '데우기만 하면 되는 미역국입니다. 혼자 사는 분이나 캠핑을 갈 때 간단히 국을 준비할 수 있습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('무가당 그릭 요거트 500g', '식품', 9000, 35,
        '설탕을 넣지 않은 꾸덕한 요거트입니다. 단백질이 많아 운동하는 분의 아침 식사로 좋습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('닭가슴살 10팩', '식품', 22000, 65,
        '부드럽게 익힌 닭가슴살을 한 팩씩 포장하였습니다. 조리하지 않고 바로 먹을 수 있어 다이어트 식단에 알맞습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('국산 벌꿀 500g', '식품', 28000, 20,
        '국내에서 생산한 아카시아 벌꿀입니다. 따뜻한 물에 타서 마시기 좋고 감사 선물로 인기가 많습니다.',
        '/images/food.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('매운맛 라면 5개', '식품', 5000, 200,
        '얼큰한 국물과 쫄깃한 면이 특징인 라면입니다. 비 오는 날이나 캠핑장에서 끓여 먹기 좋습니다.',
        '/images/food.svg', 'SALE');

-- 도서 (10개)
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('처음 만나는 자바', '도서', 28000, 40,
        '프로그래밍을 처음 배우는 사람을 위한 자바 입문서입니다. 쉬운 예제와 그림으로 변수부터 클래스까지 설명합니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('파이썬 데이터 분석 입문', '도서', 26000, 45,
        '판다스로 데이터를 정리하고 그래프를 그리는 방법을 배웁니다. 엑셀 업무를 자동으로 처리하고 싶은 분에게 좋습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('스프링 부트 쇼핑몰 만들기', '도서', 32000, 30,
        '스프링 부트와 JPA로 쇼핑몰을 처음부터 끝까지 만들어 보는 실습서입니다. 포트폴리오를 준비하는 취업 준비생에게 알맞습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('모두를 위한 인공지능', '도서', 22000, 38,
        '인공지능의 원리를 수식 없이 쉽게 풀어 쓴 교양서입니다. 챗봇과 추천 시스템이 어떻게 동작하는지 알 수 있습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('하루 10분 영어 회화', '도서', 16000, 55,
        '매일 짧은 대화 한 편으로 영어를 익히는 책입니다. 출퇴근 시간에 듣기 좋은 음성 자료를 제공합니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('마음을 쉬게 하는 문장들', '도서', 15000, 48,
        '지친 하루를 위로하는 짧은 글을 모은 에세이입니다. 잠들기 전에 읽기 좋고 친구에게 선물하기에도 알맞습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('초보자를 위한 캠핑 안내서', '도서', 18000, 27,
        '장비 고르기부터 텐트 설치, 요리까지 캠핑의 기본을 알려 주는 책입니다. 캠핑을 처음 떠나는 가족에게 추천합니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('집밥 요리 100선', '도서', 21000, 33,
        '쉽게 구할 수 있는 재료로 만드는 집밥 요리책입니다. 자취생도 따라 할 수 있도록 과정마다 사진을 실었습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('우리 아이 그림 동화', '도서', 14000, 42,
        '숲속 동물들의 우정을 그린 따뜻한 동화책입니다. 네 살부터 일곱 살 아이에게 읽어 주기 좋습니다.',
        '/images/book.svg', 'SALE');
INSERT INTO products (name, category, price, stock, description, image_url, status)
VALUES ('옛날 컴퓨터 이야기', '도서', 17000, 5,
        '컴퓨터가 발전해 온 과정을 이야기로 들려주는 책입니다. 현재는 판매하지 않는 상품입니다.',
        '/images/book.svg', 'STOP');

COMMIT;

SELECT category, COUNT(*) FROM products GROUP BY category;