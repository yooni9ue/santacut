package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 리캡 8차: 결론을 칭호·대표·마지막 한 줄·산타의 한마디로 나눠 따로 받는다. v11 실측에서 결론 한 필드가 떨어지면 결론 묶음 전체가 대체 문장이 됐다
 * ('떨어진 필드 [conclusion, …]'가 거의 모든 호출). 이제 떨어진 조각만 대체한다.
 */
class RecapPartialConclusionTest {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback
    private val gogo = phrase("gogo", "ㄱㄱ", "23번")
    private val ppalri = phrase("ppalri", "빨리", "41번")
    private val brief = briefOf(
        GIFT, listOf(gogo, ppalri, metric("night_ratio", 0.41, 99.0)),
        listOf("저녁에 다 같이 ㄱㄱ 치킨 내가 쏜다", "빨리 와 몸풀어야 됨", "빨리빨리 다들 어디임", "오늘 피시방 ㄱㄱ 하실 분"),
        RoastSlots(1, 1, 0), quotes = listOf("ㄱㄱ", "빨리"), suggested = 1, kinds = TestRoasts.dossier.kinds,
    )
    private val cards = EvidenceDrafts(
        listOf(
            EvidenceDraft("reason", 1, gogo.key, "치킨소집상", "치킨 들고 'ㄱㄱ' 외침. 저녁 판 바로 열림."),
            EvidenceDraft("cut", 2, ppalri.key, "재촉마왕상", "'빨리'로 출석 체크함. 느긋한 애들 다 쫄림."),
        ),
    )

    @Test
    fun `칭호만 떨어지면 대표와 마지막 한 줄과 산타의 한마디는 작가 것을 받고 칭호만 대체 문장이다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집왕", 4, gogo.key, "피시방 소집, 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val review = RoastReview(RoastOutput(VERDICT, cards, draft), RoastChecks.of(RoastOutput(VERDICT, cards, draft), brief, rules))

        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), review.checks.failedFields())
        val sheet = RoastSheet.EMPTY.absorb(review, brief, rules)
        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), sheet.missingFields())

        val conclusion = conclusionOf(sheet)
        assertEquals(RoastSource.FALLBACK, conclusion.title.source)
        assertEquals(RoastText("피시방 소집, 딸깍.", RoastSource.AI), conclusion.finalLine)
        assertEquals(RoastSource.AI, conclusion.santaMemo?.source)
        assertEquals(4, conclusion.heroLineId)
        assertEquals(gogo.key, conclusion.heroChipKey)
    }

    @Test
    fun `마지막 한 줄만 떨어지면 마지막 한 줄만 대체하고 다음 응답의 마지막 한 줄로 그 자리만 채운다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "피시방 소집 두 번, 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val first = RoastSheet.EMPTY.absorb(reviewOf(draft), brief, rules)
        assertEquals(listOf(ConclusionDraft.FINAL_LINE_FIELD), first.missingFields())
        assertEquals(RoastText("ㄱㄱ 소집꾼", RoastSource.AI), conclusionOf(first).title)
        assertEquals(RoastSource.FALLBACK, conclusionOf(first).finalLine.source)

        val second = first.absorb(reviewOf(draft.copy(title = "바뀌면 안 되는 칭호", finalLine = "치킨 소집, 딸깍.")), brief, rules)

        assertTrue(second.isComplete())
        val conclusion = conclusionOf(second)
        assertEquals("ㄱㄱ 소집꾼", conclusion.title.text)
        assertEquals(RoastText("치킨 소집, 딸깍.", RoastSource.AI), conclusion.finalLine)
    }

    @Test
    fun `대표만 떨어지면 대체 대표를 쓰고 칭호와 마지막 한 줄은 작가 것을 지킨다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", null, "night_ratio", "치킨 소집, 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val review = reviewOf(draft)

        assertEquals(listOf(ConclusionDraft.HERO_FIELD), review.checks.failedFields())
        val conclusion = conclusionOf(RoastSheet.EMPTY.absorb(review, brief, rules))
        assertEquals(RoastSource.AI, conclusion.title.source)
        assertEquals(RoastSource.AI, conclusion.finalLine.source)
        assertFalse(conclusion.heroChipKey == "night_ratio")
    }

    @Test
    fun `짧은 덱에서 대표 말이 근거 카드 말과 같으면 같은 칩의 남은 줄로 바꿔 끼운다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", 1, gogo.key, "치킨 소집, 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")

        val resolved = draft.resolved(brief, cards)

        assertEquals(4, resolved.heroLineId)
        assertTrue(reviewOf(draft).checks.failedFields().isEmpty(), reviewOf(draft).checks.reasonsFor(listOf(ConclusionDraft.FIELD)).toString())
    }

    private fun conclusionOf(sheet: RoastSheet): RoastConclusion = assertNotNull(sheet.toContent(brief, fallback, rules).conclusion)

    private fun reviewOf(draft: ConclusionDraft): RoastReview {
        val output = RoastOutput(VERDICT, cards, draft).resolved(brief)
        return RoastReview(output, RoastChecks.of(output, brief, rules))
    }

    companion object {
        private const val GIFT = 8000
        private const val VERDICT = "ㄱㄱ 싣고 출발, 티~원."
    }
}
