package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapFacts.COAL
import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapFacts.pusherFacts
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 6차 심사 지적 2: 방향은 카드가 아니라 버릇마다 정한다. 5차 실측에서 organizer 덱은 '○○는 언제 가능?'을 이유로 칭찬하고 '가능' 84번을 깎인 말로 썼고,
 * pusher 덱은 '이거 누가 했냐'에 '했어?' 33번 칩을 붙였다. 한 버릇을 칭찬하고 깎는 것, 채움말 깎인 말, 칩 표기가 없는 말풍선을 막는다.
 */
class RecapHabitDirectionTest {
    private val rules = TestRoasts.catalog.rules
    private val organizer = briefOf(
        ORGANIZER, listOf(metric("question_ratio", 0.18, 95.0), phrase("ganeung", "가능", "84번")), ORGANIZER_LINES, RoastSlots(1, 1, 0),
    )

    /** 2026-12-15부터 물음표 살포율은 나쁜 짓 칩이라 이유로 쓰지 못한다. 같은 회귀를 '가능' 이유와 물음표 깎인 말 쪽으로 본다. */
    @Test
    fun `회귀 - 언제 가능을 이유로 칭찬한 덱은 가능이 든 말풍선을 깎인 말로 쓰지 못한다`() {
        val cards = EvidenceDrafts(
            listOf(
                EvidenceDraft("reason", 2, PhraseFactSpec.KEY_PREFIX + "ganeung", "일정조율상", "가능한 시간을 먼저 챙긴다. 포장지가 모자라다."),
                EvidenceDraft("cut", 1, "question_ratio", "일정확인상", "물음표로 일정만 물어본다. 리본이 풀렸다."),
            ),
        )

        val checks = cards.checks(organizer, rules)

        assertTrue(organizer.sharesHabit("question_ratio", ORGANIZER_LINES[0], PhraseFactSpec.KEY_PREFIX + "ganeung", ORGANIZER_LINES[1]))
        assertTrue(checks[1].reasons.any { reason -> reason.startsWith("깎인 말과 이유·살아남은 말이 같은 버릇") }, checks[1].reasons.toString())
    }

    @Test
    fun `깎인 말 입버릇이 반대편 말풍선에 없으면 서로 다른 버릇이다`() {
        assertFalse(organizer.sharesHabit(PhraseFactSpec.KEY_PREFIX + "ganeung", ORGANIZER_LINES[1], "question_ratio", "다들 어디야?"))
    }

    @Test
    fun `채움말·기능어 입버릇은 깎인 말 칩이 되지 않는다`() {
        listOf("오늘", "가능", "진짜", "그냥", "근데", "나", "너", "우리").forEach { word -> assertTrue(rules.isCutFiller(word), word) }
        listOf("빨리", "노답", "뭐임").forEach { word -> assertFalse(rules.isCutFiller(word), word) }

        val brief = TestRoasts.brief(TestDossiers.selves(List(MESSAGES) { index -> FILLER_TEXTS[index % FILLER_TEXTS.size] }, minutesApart = 7), COAL)
        val keys = brief.facts.keys()

        listOf("oneul", "ganeung", "jinjja", "geunyang").forEach { key -> assertFalse(PhraseFactSpec.KEY_PREFIX + key in keys, "$key $keys") }
    }

    @Test
    fun `회귀 - 했어 칩에는 했어가 글자 그대로 든 말풍선만 붙는다`() {
        val pusher = briefOf(COAL, pusherFacts(), listOf("이거 누가 했냐", "숙제 다 했어?"))
        val key = PhraseFactSpec.KEY_PREFIX + "haeteo_q"

        assertFalse(pusher.quoteFits(key, 1))
        assertTrue(pusher.quoteFits(key, 2))
        val problems = EvidenceDraft("cut", 1, key, "숙제검사상", "누가 했는지 캐묻기만 한다. 루돌프가 놀랐다.").problems(pusher, rules)
        assertTrue(problems.contains("말풍선에 칩 입버릇('했어?')이 없다"), problems.toString())
    }

    @Test
    fun `회귀 - 입버릇 칩은 본인이 가장 많이 친 꼴로 찍혀 본인 말풍선이 칩과 맞는다`() {
        val messages = TestDossiers.selves(List(MESSAGES) { index -> ASKER_TEXTS[index % ASKER_TEXTS.size] }, minutesApart = 7)
        val brief = TestRoasts.brief(messages, COAL)
        val key = PhraseFactSpec.KEY_PREFIX + "haeteo_q"
        val entry = checkNotNull(TestRoasts.dossier.phrases.find("haeteo_q"))

        assertEquals("했냐", RoastLines.of(messages, rules).mostFrequentForm(entry))
        assertTrue(brief.hasFact(key), brief.facts.keys().toString())
        assertEquals("'했냐'", brief.chipOf(key)?.label)
        val lineId = (1..MESSAGES).first { id -> brief.quoteOf(id) == "이거 누가 했냐" }
        assertTrue(brief.quoteFits(key, lineId))
    }

    companion object {
        private const val ORGANIZER = 7671

        /** '했어?' 묶음을 주로 '했냐'로 친 합성 말풍선. */
        private val ASKER_TEXTS = listOf("이거 누가 했냐", "숙제는 했냐 다들", "내일 저녁 뭐 먹을지 정하자", "이거 누가 했냐", "숙제 다 했어?")
        private const val MESSAGES = 150

        /** 합성 organizer의 본인 말풍선. */
        private val ORGANIZER_LINES = listOf("○○는 언제 가능?", "다들 토요일 몇 시 가능?")

        /** 채움말만 잔뜩 친 합성 말풍선. */
        private val FILLER_TEXTS = listOf("오늘 가능?", "오늘 진짜 가능", "그냥 오늘 하자", "빨리 와 빨리", "진짜 그냥 가능")
    }
}
