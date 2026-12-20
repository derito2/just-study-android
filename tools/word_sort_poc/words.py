"""0.21.1 PR B (D0211-2): the invented word set for Word Sort by meaning (never the owner's notes).

250 words "korean = english", each with its right category of the 15 (core/korean Categories.kt) or "none". The meanings
are chosen outside the fixed lists; "none" holds words of no category and ambiguous ones (Salmon: animal or food), which
the strict rule must leave out. Half "tune" sets the threshold and margin; half "measure" is only measured.
Writes app/src/androidTest/assets/word-sort-poc/words.json.  Run: python3 -I tools/word_sort_poc/words.py
"""
import json
import re
import pathlib

WORDS = {
    "colors": "진홍색 Crimson|청록색 Turquoise|라벤더색 Lavender|주홍색 Scarlet|에메랄드색 Emerald|적갈색 Maroon|남색 Indigo|"
              "자홍색 Magenta|버건디색 Burgundy|시안색 Cyan|연자주색 Mauve|틸색 Teal|황토색 Ochre",
    "family": "조상 Ancestor|후손 Descendant|쌍둥이 Twin|계모 Stepmother|의붓아버지 Stepfather|증조할머니 Great-grandmother|"
              "맏이 Firstborn|신랑 Groom|신부 Bride|약혼자 Fiance|고아 Orphan|가문 Clan|혈육 Kin",
    "animals": "낙타 Camel|하마 Hippo|코뿔소 Rhinoceros|캥거루 Kangaroo|펭귄 Penguin|독수리 Eagle|부엉이 Owl|악어 Crocodile|"
               "다람쥐 Squirrel|고슴도치 Hedgehog|앵무새 Parrot|너구리 Raccoon|표범 Leopard",
    "body": "팔꿈치 Elbow|손목 Wrist|발목 Ankle|이마 Forehead|턱 Chin|볼 Cheek|눈썹 Eyebrow|속눈썹 Eyelash|손톱 Fingernail|"
            "배꼽 Navel|허벅지 Thigh|갈비뼈 Rib|폐 Lungs",
    "food": "오이 Cucumber|당근 Carrot|시금치 Spinach|버섯 Mushroom|복숭아 Peach|만두 Dumpling|김밥 Gimbap|비빔밥 Bibimbap|"
            "불고기 Bulgogi|옥수수 Corn|땅콩 Peanut|꿀 Honey|배 Pear|레몬 Lemon",
    "drinks": "막걸리 Makgeolli|식혜 Sikhye|칵테일 Cocktail|위스키 Whisky|보드카 Vodka|샴페인 Champagne|레모네이드 Lemonade|"
              "스무디 Smoothie|코코아 Cocoa|에스프레소 Espresso|라떼 Latte|사케 Sake|수정과 Cinnamon punch",
    "weather": "우박 Hail|이슬비 Drizzle|장마 Monsoon|미세먼지 Fine dust|홍수 Flood|가뭄 Drought|서리 Frost|폭염 Heat wave|"
               "습도 Humidity|예보 Forecast|이슬 Dew|눈보라 Blizzard|회오리바람 Tornado",
    "clothes": "반바지 Shorts|조끼 Vest|블라우스 Blouse|넥타이 Necktie|슬리퍼 Slippers|샌들 Sandals|목도리 Muffler|"
               "귀걸이 Earrings|목걸이 Necklace|한복 Hanbok|수영복 Swimsuit|우비 Raincoat|앞치마 Apron",
    "numbers": "열다섯 Fifteen|마흔 Forty|쉰 Fifty|아흔 Ninety|십삼 Thirteen|십칠 Seventeen|다섯째 Fifth|열째 Tenth|"
               "두 배 Double|수십 Dozens|조 Trillion|육십 Sixty|팔십 Eighty",
    "days": "새벽 Dawn|정오 Noon|자정 Midnight|평일 Weekday|공휴일 Holiday|일월 January|삼월 March|팔월 August|"
            "십이월 December|세기 Century|생일 Birthday|밤새 Overnight|오늘 밤 Tonight",
    "emotions": "슬픔 Sadness|분노 Rage|질투 Jealousy|설렘 Thrill|그리움 Longing|부끄러움 Shame|후회 Regret|"
                "실망 Disappointment|감사 Gratitude|외로움 Loneliness|짜증 Annoyance|행복 Happiness|두려움 Dread",
    "transportation": "헬리콥터 Helicopter|트램 Tram|요트 Yacht|스쿠터 Scooter|구급차 Ambulance|소방차 Fire engine|"
                      "승강장 Platform|고속도로 Highway|신호등 Traffic light|횡단보도 Crosswalk|주차장 Parking lot|"
                      "여객선 Ferry|기관차 Locomotive",
    "jobs": "소방관 Firefighter|약사 Pharmacist|기자 Reporter|회계사 Accountant|건축가 Architect|미용사 Hairdresser|"
            "군인 Soldier|조종사 Pilot|비서 Secretary|통역사 Interpreter|판사 Judge|치과의사 Dentist|수의사 Veterinarian",
    "house": "다락방 Attic|지하실 Basement|베란다 Balcony|천장 Ceiling|커튼 Curtain|냉장고 Refrigerator|세탁기 Washing machine|"
             "전자레인지 Microwave|서랍 Drawer|거울 Mirror|베개 Pillow|이불 Blanket|차고 Garage",
    "school": "칠판 Blackboard|교과서 Textbook|사전 Dictionary|성적표 Report card|교장 Principal|졸업 Graduation|"
              "입학 Enrollment|강의 Lecture|학기 Semester|장학금 Scholarship|출석 Attendance|운동장 Playground|"
              "시험 감독관 Proctor",
    # no category of the 15
    "none": "자유 Freedom|정치 Politics|경제 Economy|문화 Culture|기술 Technology|법 Law|평화 Peace|전쟁 War|종교 Religion|"
            "성공 Success|실패 Failure|약속 Promise|비밀 Secret|이유 Reason|방법 Method|문제 Problem|의견 Opinion|"
            "경험 Experience|기회 Chance|목표 Goal|습관 Habit|규칙 Rule|소식 News|여행 Trip|쇼핑 Shopping|운동 Exercise|"
            "음악 Music|영화 Movie|사진 Photo|컴퓨터 Computer|전화 Phone|돈 Money|열쇠 Key|종이 Paper|상자 Box|"
            "빨리 Quickly|천천히 Slowly|가다 To go|기다리다 To wait|찾다 To find|열다 To open|쉽다 To be easy",
    # ambiguous between two categories: the strict rule must leave them out too
    "ambiguous": "체리 Cherry|초콜릿 Chocolate|박하 Mint|크림 Cream|올리브 Olive|연어 Salmon|오징어 Squid|꽃게 Crab|"
                 "굴 Oyster|문어 Octopus|라임 Lime|복숭앗빛 Peach-colored",
}

rows = []
for category, text in WORDS.items():
    for i, pair in enumerate(text.split("|")):
        korean, english = re.match(r"([^A-Za-z]+) ([A-Za-z].*)", pair).groups()  # the Korean may have spaces (두 배)
        rows.append({"korean": korean, "english": english, "category": "none" if category == "ambiguous" else category,
                     "kind": category if category in ("none", "ambiguous") else "theme", "half": "tune" if i % 2 == 0 else "measure"})
assert len(rows) == 250, len(rows)
assert sum(r["category"] == "none" for r in rows) >= 40
out = pathlib.Path(__file__).resolve().parents[2] / "app/src/androidTest/assets/word-sort-poc/words.json"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(json.dumps(rows, ensure_ascii=False, indent=1) + "\n")
print(len(rows), "words;", sum(r["half"] == "tune" for r in rows), "tune")
