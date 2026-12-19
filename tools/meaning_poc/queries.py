"""0.21.0 PR E: the PoC's queries, each with the entries (Korean words of corpus.py) that answer it. Invented.
A query counts as found when one of its answers is in the top 5 (recall@5)."""

FOOD = "밥 김치 라면 비빔밥 불고기 떡볶이 김밥 국 찌개 빵 고기 생선 계란 국수 만두 반찬 떡 죽 치킨"
VEG = "채소 당근 양파 감자 배추 마늘 고추 토마토 버섯 콩"
FRUIT = "과일 사과 배 포도 딸기 수박 바나나 귤 복숭아 감"
DRINKS = "물 커피 차 녹차 우유 주스 맥주 소주 술 와인 콜라 음료수"
ALCOHOL = "맥주 소주 술 와인"
VEHICLES = "기차 버스 지하철 택시 자전거 비행기 자동차 오토바이 여객선"
COLD = "춥다 눈 기온 얼음"
RAIN = "비 우산 장마 천둥 태풍 구름 흐리다"
SAD = "슬프다 우울하다 외롭다 울다 눈물"
HAPPY = "기쁘다 행복하다 신나다 웃다"
ILL = "아프다 감기 열 기침 병원 약 의사 다치다"
BODY = "머리 얼굴 코 입 귀 손 발 다리 어깨 이 허리"
FAMILY = "가족 엄마 아빠 형 누나 언니 오빠 동생 할머니 할아버지 아들 딸 남편 아내 아기 부모님 삼촌 이모 사촌"
FURNITURE = "침대 의자 책상 소파 냉장고 세탁기 거울"
ROOMS = "방 부엌 화장실 거실"
SCHOOL_THINGS = "책 공책 연필 지우개 가방"
JOBS = "회사원 경찰 소방관 요리사 간호사 가수 기자 은행원 농부 군인 의사 선생님"
PAY = "돈 카드 현금 계산하다 거스름돈 지갑 영수증"
ANIMALS = "개 고양이 새 물고기 소 말 돼지 닭 토끼 호랑이 곰 원숭이"
WILD = "호랑이 곰 원숭이"
NATURE = "산 바다 강 나무 꽃 숲 호수 섬"
SPORTS = "운동 축구 야구 농구 수영 등산 테니스 달리기"
MUSIC = "노래 음악 피아노 기타 가수 춤"
DAYS = "오늘 내일 어제 주말 월요일 일요일 작년"
MEALS = "아침 점심 저녁 밥"

ENGLISH = [
 ("food", FOOD), ("something to eat for breakfast", "빵 계란 밥 죽 우유 아침"), ("spicy food", "김치 떡볶이 고추 라면 찌개"),
 ("things you ride", VEHICLES), ("public transportation", "버스 지하철 기차 택시 정류장 역 교통"),
 ("flying somewhere", "비행기 공항"), ("weather when it's cold", COLD), ("rainy weather", RAIN),
 ("a hot summer day", "덥다 수박 시원하다"), ("the sky after rain", "무지개 하늘 구름 맑다"),
 ("feeling sad", SAD), ("feeling happy", HAPPY), ("being afraid", "무섭다 긴장하다 걱정하다 천둥"),
 ("being tired", "피곤하다"), ("having nothing to do", "심심하다"),
 ("getting sick", ILL), ("parts of the body", BODY), ("a headache", "머리 아프다 약"),
 ("relatives", FAMILY), ("my mother's sister", "이모"), ("older siblings", "형 누나 언니 오빠"),
 ("furniture", FURNITURE), ("rooms of a house", ROOMS), ("where you sleep", "침대 이불 베개 방"),
 ("school supplies", SCHOOL_THINGS), ("taking a test", "시험 공부하다 질문 대답"), ("a person who teaches", "선생님 가르치다"),
 ("jobs", JOBS), ("someone who works in a hospital", "의사 간호사 병원"), ("getting paid", "월급 돈 일하다"),
 ("paying for things", PAY), ("too expensive", "비싸다 가격"), ("getting money back for a purchase", "환불 거스름돈 영수증"),
 ("places to buy things", "가게 시장 백화점 마트"), ("animals", ANIMALS), ("wild animals", WILD),
 ("farm animals", "소 돼지 닭 말"), ("pets", "개 고양이 토끼"), ("places in nature", NATURE),
 ("water you can swim in", "바다 강 호수 수영"), ("sports", SPORTS), ("ball games", "축구 야구 농구 테니스"),
 ("music", MUSIC), ("hobbies", "독서 그림 사진 게임 요리 여행 음악 피아노 기타"),
 ("days of the week", "월요일 일요일 주말"), ("meals of the day", MEALS), ("alcoholic drinks", ALCOHOL),
 ("hot drinks", "커피 차 녹차"), ("fruit", FRUIT), ("vegetables", VEG),
]

KOREAN = [
 ("탈것", VEHICLES), ("음식", FOOD), ("날씨", "날씨 비 눈 바람 맑다 흐리다 덥다 춥다"), ("가족", FAMILY),
 ("감정", SAD + " " + HAPPY + " 화나다 무섭다"), ("과일", FRUIT), ("채소", VEG), ("동물", ANIMALS), ("운동", SPORTS),
 ("직업", JOBS), ("가구", FURNITURE), ("돈", PAY), ("몸", BODY), ("병", ILL), ("학용품", SCHOOL_THINGS),
 ("음료", DRINKS), ("술", ALCOHOL), ("자연", NATURE), ("취미", "독서 그림 사진 게임 요리 여행 음악 피아노 기타 등산"),
 ("요일", "월요일 일요일 주말"), ("식사", MEALS + " 반찬"), ("교통", "교통 버스 지하철 기차 택시 신호등"),
 ("비 오는 날", RAIN), ("추운 날씨", COLD), ("슬픈 기분", SAD), ("아픈 사람", ILL), ("쇼핑하다", "쇼핑 사다 가게 시장 백화점 마트"),
 ("공부", "공부하다 학교 숙제 시험 배우다 도서관"), ("집안일", "청소하다 세탁기 부엌 요리"), ("휴일", "주말 방학 휴가 일요일"),
]

# Words that are NOT in the corpus, with what in it is close.
MISSING = [
 ("cucumber", VEG), ("lemon", FRUIT), ("truck", "자동차 버스 오토바이 운전하다"), ("helicopter", "비행기 공항"),
 ("lion", WILD), ("elephant", ANIMALS), ("dentist", "이 의사 병원"), ("nephew", FAMILY),
 ("wardrobe", FURNITURE + " 방"), ("kindergarten", "학교 학생 선생님 교실"), ("snowman", "눈 춥다"),
 ("thunderstorm", "천둥 비 태풍 바람"), ("grief", SAD), ("anxiety", "걱정하다 긴장하다 무섭다"),
 ("toothache", "이 아프다 병원 의사"), ("pharmacy", "약 병원 의사"), ("tuition", "학교 대학교 수업 돈"),
 ("salesperson", "가게 손님 팔다 은행원"), ("coins", PAY), ("bakery", "빵 가게"),
 ("lemonade", "주스 음료수 콜라"), ("espresso", "커피 카페"), ("volleyball", SPORTS),
 ("violin", MUSIC), ("dawn", "아침 일찍 밤"), ("midnight", "밤 시간"), ("dolphin", "물고기 바다"),
 ("waterfall", "강 산 호수 물"), ("baker", JOBS + " 빵 요리사"), ("tram", "지하철 기차 버스 교통"),
]

NOTHING = [
 "quantum physics", "tax law", "blockchain", "photosynthesis", "semiconductor manufacturing",
 "the Roman Empire", "operating system kernel", "nuclear reactor", "parliament election", "cryptography",
 "chemical bonds", "insurance policy", "DNA replication", "thermodynamics", "programming language",
 "tectonic plates", "patent infringement", "linear algebra", "satellite orbit", "philosophy of mind",
]

# 0.21.0 PR E, second round (written and committed before running them; never used to set anything):
# 20 queries by sense or with words that are not in the corpus, and 20 with nothing related.
NEW_RELATED = [
 ("something sweet to drink", "주스 콜라 달다 음료수 우유"), ("a rainy season umbrella", "우산 장마 비"),
 ("getting angry", "화나다"), ("a sore throat and cough", "기침 감기 아프다 열 약"),
 ("grandparents", "할머니 할아버지"), ("going to work in the morning", "출근하다 회사 지하철 아침"),
 ("cheap prices at the market", "싸다 시장 가격 할인"), ("sleeping", "침대 이불 베개 밤"),
 ("손님", "손님 가게 백화점 마트"), ("빨래", "세탁기 청소하다"),
 ("zucchini", VEG), ("mango", FRUIT), ("van", "자동차 버스 택시 운전하다"),
 ("giraffe", ANIMALS), ("surgeon", "의사 병원 간호사"), ("granddaughter", FAMILY),
 ("bookshelf", FURNITURE + " 책"), ("blizzard", COLD + " 바람"), ("joy", HAPPY), ("drums", MUSIC),
]

NEW_NOTHING = [
 "income tax return", "machine learning model", "black hole", "constitutional court", "vaccine development",
 "stock options", "software compiler", "medieval castle architecture", "climate policy treaty", "electric circuit",
 "molecular biology", "foreign exchange rate", "data privacy regulation", "rocket propulsion", "economic recession",
 "string theory", "corporate merger", "geometry proof", "cloud computing", "renaissance art history",
]
