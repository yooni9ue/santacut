package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 13차(작가 프롬프트 18판): 이름 가리기 회귀, 근거 판정, 훅 줄 표시, 카드 살리기, 밈 틀 메뉴, 결론 꼴, 판정·한마디·칭호 근거, 말수 적은 사람.
 * 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화 여섯 개와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound13Test {
    private val rules = TestRoasts.catalog.rules

    /** 합성 '운동 모임' 덱: '가자' 27번, '헉' 9번. 말풍선은 이 테스트를 위해 지었다. */
    private val gym = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "9번")),
        listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 그냥 가자", "다들 헬스 가자 오늘은 하체"),
        RoastSlots(2, 1, 0), quotes = listOf("가자"), transcript = true,
    )

    @Test
    fun `차례 말 번째는 다른 사람이 두 번째야라고 해도 이름으로 배우지 않는다`() {
        assertNull(NameStems(rules.nameSurnames.toSet(), rules.nameExceptions.toSet()).split("번째야"))
        assertFalse("번째" in rules.scrub("이번엔 두 번째야").names)
        assertTrue(rules.bareGivenNamesIn("두 번째야") { false }.isEmpty())

        val messages = listOf(message(0, "이번 주만 세 번째 지각 아님?"), message(1, "아니 두 번째야", PARTNER))
        val masked = mutableListOf<String>()
        val learned = mutableListOf<String>()
        val contexts = LineContexts.of(messages, setOf(1), rules, null, "이번 주만 세 번째 지각 아님?", masked, learned)

        assertFalse("번째" in learned, learned.toString())
        assertEquals(listOf("[다른 사람] +1분|아니 두 번째야"), contexts.toInput(listOf(1)).getValue("1"))
    }

    @Test
    fun `앞뒤 창의 요일과 해야 꼴은 이름으로 가리지 않고 성명 꼴은 그대로 가린다`() {
        assertTrue(rules.bareFullNamesIn("오늘 신청해야 목요일 도착함") { false }.isEmpty())
        assertEquals(listOf("박서진"), rules.bareFullNamesIn("박서진 오늘 신청해야 목요일 도착함") { false })
    }

    @Test
    fun `본인 말풍선의 짧은 조각은 작은따옴표로 들 수 있고 길거나 대화에 없는 인용은 떨어진다`() {
        assertTrue(quoteReasons("'놓고 옴' 한마디로 수영 접음.").isEmpty())
        assertTrue(quoteReasons("'수영복 놓고 옴 그냥' 하고 끝냄.").any { reason -> "목록 밖 인용" in reason })
        assertTrue(quoteReasons("'물 차갑다'로 수영 접음.").any { reason -> "목록 밖 인용" in reason })
    }

    @Test
    fun `칩 값의 수는 판정 한 줄과 마지막 한 줄에 써도 지어낸 수가 아니다`() {
        val verdict = RoastChecks.verdictProblemsOf("'가자' 27번에 산타도 따라감.", gym, rules)
        assertFalse(verdict.any { reason -> "숫자 표현" in reason }, verdict.toString())
        val invented = RoastChecks.verdictProblemsOf("'가자' 31번에 산타도 따라감.", gym, rules)
        assertTrue(invented.any { reason -> "숫자 표현" in reason && RoastSeverity.isHard(reason) }, invented.toString())
    }

    @Test
    fun `순위 자리 뒤에는 받침 뒤 조사만 붙일 수 있다`() {
        assertFalse(finalReasons("{rank}도 본인 말론 '가자'.").any { reason -> "순위 자리 뒤에" in reason })
        assertTrue(finalReasons("{rank}로 끝난 '가자'.").any { reason -> "순위 자리 뒤에" in reason && RoastSeverity.isHard(reason) })
        assertTrue(finalReasons("{rank}등 찍은 '가자'.").any { reason -> "순위 자리 뒤에" in reason })
    }

    @Test
    fun `관찰이 깨끗하면 펀치의 비유 낱말 하나는 받고 둘째 낱말부터 무거운 벌점이다`() {
        val one = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.").problems(gym, rules)
        assertTrue(one.none { reason -> EvidenceDraft.INVENTED_SCENE in reason || EvidenceDraft.INVENTED in reason }, one.toString())
        val two = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 고무장갑이랑 영양제가 같이 날아옴.").problems(gym, rules)
        assertTrue(two.any { reason -> EvidenceDraft.INVENTED_SCENE in reason && !RoastSeverity.isHard(reason) }, two.toString())
    }

    @Test
    fun `라벨이 고른 말풍선의 한 글자 말로 시작하면 지어낸 첫머리가 아니다`() {
        assertNull(gym.inventedLabelHeadIn("헉빈손상", rules.labelSuffix, rules, 2))
        assertEquals("헉빈손", gym.inventedLabelHeadIn("헉빈손상", rules.labelSuffix, rules, 1))
    }

    @Test
    fun `정산과 회비는 대화에 없으면 지어낸 낱말이고 덱 공용 사무 낱말은 받는다`() {
        assertEquals("정산", gym.inventedNounIn("정산 공지로 수영 소집함.", rules))
        assertNull(gym.inventedNounIn("수영 출석부에 고지서까지 붙임.", rules))
    }

    private fun quoteReasons(text: String): List<String> =
        TextProblems.of(text, RoastTextKind.VERDICT_LINE, gym, rules).toList().filter { reason -> "인용" in reason }

    private fun finalReasons(text: String): List<String> =
        ConclusionDraft("가자왕", 1, GAJA, text).checks(gym, rules).first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 20, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val GIFT = 8120
        private const val REASON = "reason"
        private const val GAJA = "phrase_gaja"
    }
}
