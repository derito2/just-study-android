package com.dero.juststudykorean.data.notes

import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind.Grammar
import com.dero.juststudykorean.korean.notes.NoteKind.Sentence
import com.dero.juststudykorean.korean.notes.NoteKind.Word

/**
 * FASE_14_PLAN PR 2 task 4: 30 invented notes (10 of each kind), common level 1–2 Korean, never the owner's (D14-8).
 * Among them: a long meaning, 3 examples, and a long explanation line the PDF has to split.
 */
val NOTES_30: List<NoteEntry> = listOf(
    NoteEntry(Word, "사과", "apple", "a fruit at the market", examples = listOf("사과를 샀어요." to "I bought apples."), note = "sweet in autumn"),
    NoteEntry(Word, "학교", "school", examples = listOf("학교에 가요." to "I go to school.", "학교가 커요." to "The school is big.", "학교에서 공부해요." to "I study at school.")),
    NoteEntry(
        Word, "다락", "a very small room under the roof of a traditional house where people keep old things and dry food in winter",
        examples = listOf("다락에 올라가요." to "I go up to the attic."),
    ),
    NoteEntry(Word, "우유", "milk", examples = listOf("우유를 마셔요." to "I drink milk.")),
    NoteEntry(Word, "친구", "friend", "a word from a drama", examples = listOf("친구를 만나요." to "I meet a friend.")),
    NoteEntry(Word, "시장", "market", note = "also means mayor"),
    NoteEntry(Word, "버스", "bus", examples = listOf("버스를 타요." to "I take the bus.")),
    NoteEntry(Word, "의자", "chair", examples = listOf("의자에 앉아요." to "I sit on the chair.")),
    NoteEntry(Word, "날씨", "weather", examples = listOf("날씨가 좋아요." to "The weather is nice.")),
    NoteEntry(Word, "가방", "bag", "seen on a shop sign"),

    NoteEntry(Sentence, "비가 와요.", "It is raining."),
    NoteEntry(Sentence, "배가 고파요.", "I am hungry.", "heard at lunch"),
    NoteEntry(Sentence, "어디에 가요?", "Where are you going?"),
    NoteEntry(Sentence, "같이 먹을까요?", "Shall we eat together?", note = "polite and friendly"),
    NoteEntry(Sentence, "내일 시간 있어요?", "Do you have time tomorrow?"),
    NoteEntry(Sentence, "이거 얼마예요?", "How much is this?", "at a market"),
    NoteEntry(Sentence, "천천히 말해 주세요.", "Please speak slowly."),
    NoteEntry(Sentence, "오늘 정말 추워요!", "It is really cold today!"),
    NoteEntry(Sentence, "저는 학생이에요.", "I am a student."),
    NoteEntry(Sentence, "주말에 영화를 봤어요.", "I watched a movie on the weekend.", note = "past tense"),

    NoteEntry(
        Grammar, "-아서/어서", "so, because", "a friend's message", listOf("A/V + 아서", "A/V + 어서", "하다 → 해서"),
        "It joins a reason or a first action to what follows, and it is never used with commands or suggestions in the same sentence",
        listOf("비가 와서 집에 있어요." to "It rains, so I stay home.", "배가 고파서 밥을 먹었어요." to "I was hungry, so I ate.", "늦어서 미안해요." to "Sorry I am late."),
    ),
    NoteEntry(Grammar, "-고", "and", structure = listOf("A/V + 고"), examples = listOf("밥을 먹고 학교에 가요." to "I eat and go to school.")),
    NoteEntry(Grammar, "-지만", "but", explanation = "It joins two opposite ideas.", examples = listOf("작지만 좋아요." to "It is small but good.")),
    NoteEntry(Grammar, "-(으)니까", "because, so", "a textbook", explanation = "It can be used with commands.", examples = listOf("추우니까 들어가세요." to "It is cold, so go in.")),
    NoteEntry(Grammar, "-(으)면", "if, when", structure = listOf("V + 면", "V + 으면"), examples = listOf("시간이 있으면 와요." to "Come if you have time.")),
    NoteEntry(Grammar, "-고 싶다", "to want to", examples = listOf("집에 가고 싶어요." to "I want to go home."), note = "only for yourself"),
    NoteEntry(Grammar, "-(으)ㄹ 수 있다", "can, to be able to", examples = listOf("한국어를 할 수 있어요." to "I can speak Korean.")),
    NoteEntry(Grammar, "-아야/어야 하다", "to have to", explanation = "It says what you must do.", examples = listOf("숙제를 해야 해요." to "I have to do homework.")),
    NoteEntry(Grammar, "-는 것", "the act of doing", examples = listOf("읽는 것을 좋아해요." to "I like reading.")),
    NoteEntry(Grammar, "-(으)러 가다", "to go in order to", "a song title", examples = listOf("밥 먹으러 가요." to "I go to eat.")),
)
