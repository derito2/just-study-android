"""0.21.1 PR B, second try (D0211-2): a NEW invented set of 250 words for Word Sort by meaning (never the owner's notes).

Labeled with the rules in docs/poc/15-word-sort.md (second try), written and committed before this set: a word goes in a
category only if a learner would put it there without hesitating; if it fits two, or none of the 15, it is "none".
No word or meaning of the first set (words.py) is reused. Half "tune" sets the threshold and margin; half "measure" is
only measured. Writes app/src/androidTest/assets/word-sort-poc/words2.json.  Run: python3 -I tools/word_sort_poc/words2.py
"""
import json
import pathlib
import re

WORDS = {
    "colors": "금빛 Golden|은회색 Silver-gray|상아색 Off-white|옥색 Jade-colored|살구색 Apricot-colored|담청색 Azure|"
              "자주색 Plum-colored|진녹색 Forest-green|회청색 Slate-gray|붉은색 Reddish|푸르스름하다 To be bluish|"
              "노르스름하다 To be yellowish|밤색 Chestnut-colored",
    "family": "시아버지 Father-in-law|며느리 Daughter-in-law|사위 Son-in-law|증손자 Great-grandson|부부 Married couple|"
              "의붓딸 Stepdaughter|의붓아들 Stepson|이복형제 Half-brother|이복자매 Half-sister|새엄마 Stepmom|"
              "증조할아버지 Great-grandfather|새아빠 Stepdad|맏며느리 Eldest daughter-in-law",
    "animals": "오리너구리 Platypus|수달 Otter|고릴라 Gorilla|치타 Cheetah|판다 Panda|코알라 Koala|공작 Peacock|백조 Swan|"
               "갈매기 Seagull|달팽이 Snail|지렁이 Earthworm|하이에나 Hyena|사슴벌레 Stag beetle",
    "body": "정강이 Shin|엉덩이 Buttocks|콧구멍 Nostril|잇몸 Gums|쇄골 Collarbone|척추 Spine|근육 Muscle|신장 Kidney|"
            "겨드랑이 Armpit|주먹 Fist|발뒤꿈치 Heel|목구멍 Throat|무릎뼈 Kneecap",
    "food": "가지 Eggplant|브로콜리 Broccoli|고추 Chili|콩 Beans|라면 Ramen|짜장면 Jajangmyeon|갈비 Galbi|"
            "아이스크림 Ice cream|팥빙수 Patbingsu|도넛 Donut|파인애플 Pineapple|망고 Mango|블루베리 Blueberry|소시지 Sausage",
    "drinks": "아메리카노 Americano|카푸치노 Cappuccino|탄산수 Seltzer|사이다 Cider|밀크셰이크 Milkshake|동동주 Dongdongju|"
              "데킬라 Tequila|럼 Rum|진 Gin|에이드 Ade|두유 Soymilk|콤부차 Kombucha|에그노그 Eggnog",
    "weather": "뇌우 Thunderstorm|폭우 Downpour|진눈깨비 Sleet|무더위 Sweltering heat|산들바람 Breeze|돌풍 Gust|"
               "아지랑이 Heat haze|강수량 Precipitation|기압 Air pressure|맑은 하늘 Clear skies|폭설 Heavy snowfall|"
               "습기 Dampness|빗방울 Raindrop",
    "clothes": "카디건 Cardigan|후드티 Hoodie|레깅스 Leggings|여름 원피스 Sundress|턱시도 Tuxedo|비키니 Bikini|"
               "터틀넥 Turtleneck|멜빵 Suspenders|파카 Parka|비니 Beanie|로퍼 Loafers|하이힐 High heels|스타킹 Stockings",
    "numbers": "열여덟 Eighteen|열아홉 Nineteen|일흔 Seventy|십사 Fourteen|십육 Sixteen|십억 Billion|넷째 Fourth|"
               "여섯째 Sixth|일곱째 Seventh|아홉째 Ninth|삼십삼 Thirty-three|이십일 Twenty-one|오십오 Fifty-five",
    "days": "해질녘 Dusk|한낮 Midday|이월 February|사월 April|유월 June|칠월 July|구월 September|시월 October|"
            "십일월 November|십 년 Decade|격주 Biweekly|주중 Midweek|월말 Month-end",
    "emotions": "우울 Gloom|불안 Unease|안도 Relief|놀라움 Astonishment|자부심 Pride|수치심 Humiliation|원망 Resentment|"
                "공포 Terror|연민 Compassion|만족 Satisfaction|흥분 Excitement|애정 Affection|경멸 Contempt",
    "transportation": "잠수함 Submarine|열기구 Hot-air balloon|우주선 Spaceship|카누 Canoe|리무진 Limousine|마차 Carriage|"
                      "지게차 Forklift|모노레일 Monorail|비행장 Airfield|항구 Harbor|활주로 Runway|선착장 Pier|전철 Metro",
    "jobs": "은행원 Bank teller|우체부 Mail carrier|배관공 Plumber|목수 Carpenter|정비사 Mechanic|사서 Librarian|"
            "과학자 Scientist|화가 Painter|작가 Writer|경비원 Security guard|웨이터 Waiter|운동선수 Athlete|외교관 Diplomat",
    "house": "욕조 Bathtub|싱크대 Sink|옷장 Wardrobe|책장 Bookshelf|카펫 Carpet|벽난로 Fireplace|수도꼭지 Faucet|"
             "초인종 Doorbell|청소기 Vacuum cleaner|선풍기 Electric fan|전등 Lamp|굴뚝 Chimney|옥상 Rooftop",
    "school": "시간표 Timetable|쪽지 시험 Pop quiz|받아쓰기 Dictation|담임 Homeroom|입학식 Entrance ceremony|수학 Math|"
              "과학 Science|연필깎이 Sharpener|크레파스 Crayon|기숙사 Dormitory|학점 Course credit|논문 Thesis|수업료 Tuition",
    # rule 3: of none of the 15
    "none": "행운 Luck|시간 Time|장소 Place|이름 Name|생각 Thought|꿈 Dream|계획 Plan|질문 Question|대답 Answer|소리 Sound|"
            "모양 Shape|크기 Size|무게 Weight|거리 Distance|속도 Speed|힘 Strength|건강 Health|안전 Safety|위험 Danger|"
            "환경 Environment|사회 Society|나라 Country|도시 City|세계 World|인터넷 Internet|이메일 Email|게임 Game|노래 Song|"
            "춤 Dance|그림 Picture|선물 Gift|파티 Party|쓰레기 Trash|소음 Noise|사고 Accident|축제 Festival|돕다 To help|"
            "앉다 To sit|서다 To stand|자다 To sleep|조용하다 To be quiet|비싸다 To be expensive|항상 Always",
    # rule 2: it fits two categories, so "none"
    "two": "랍스터 Lobster|장어 Eel|조개 Clam|메추리 Quail|칠면조 Turkey|낙지 Small octopus|와인잔 Wineglass|쟁반 Tray|"
           "컵 Cup|도시락 Lunchbox|산호색 Coral",
}

rows = []
for category, text in WORDS.items():
    for i, pair in enumerate(text.split("|")):
        korean, english = re.match(r"([^A-Za-z]+) ([A-Za-z].*)", pair).groups()  # the Korean may have spaces (십 년)
        none = category in ("none", "two")
        rows.append({"korean": korean, "english": english, "category": "none" if none else category,
                     "kind": category if none else "theme", "half": "tune" if i % 2 == 0 else "measure"})
assert len(rows) == 250, len(rows)
assert sum(r["category"] == "none" for r in rows) >= 40
first = json.loads((pathlib.Path(__file__).resolve().parents[2] / "app/src/androidTest/assets/word-sort-poc/words.json").read_text())
assert not {r["korean"] for r in first} & {r["korean"] for r in rows}, "a word of the first set"
assert not {r["english"].lower() for r in first} & {r["english"].lower() for r in rows}, "a meaning of the first set"
out = pathlib.Path(__file__).resolve().parents[2] / "app/src/androidTest/assets/word-sort-poc/words2.json"
out.write_text(json.dumps(rows, ensure_ascii=False, indent=1) + "\n")
print(len(rows), "words;", sum(r["half"] == "tune" for r in rows), "tune;", sum(r["category"] == "none" for r in rows), "none")
