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
        RoastSlots(1, 1, 0), quotes = listOf("ㄱㄱ", "빨리"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true,
    )
    private val cards = EvidenceDrafts(
        listOf(
            EvidenceDraft("reason", 1, gogo.key, "치킨소집상", "치킨 쏜다며 'ㄱㄱ'로 저녁 모임 잡았음. 지갑이 제일 먼저 출석함."),
            EvidenceDraft("cut", 2, ppalri.key, "재촉마왕상", "몸풀어야 된다며 '빨리'로 출석 부름. 느긋하던 애들 전부 뛰는 중."),
        ),
    )

    @Test
    fun `칭호만 떨어지면 대표와 마지막 한 줄과 산타의 한마디는 작가 것을 받고 칭호만 대체 문장이다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집 3호", 4, gogo.key, "피시방 소집, {rank} 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val review = RoastReview(RoastOutput(VERDICT, cards, draft), RoastChecks.of(RoastOutput(VERDICT, cards, draft), brief, rules))

        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), review.checks.failedFields())
        val sheet = RoastSheet.EMPTY.absorb(review, brief, rules)
        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), sheet.missingFields())

        val conclusion = conclusionOf(sheet)
        assertEquals(RoastSource.FALLBACK, conclusion.title.source)
        assertEquals(RoastText("피시방 소집, {rank} 딸깍.", RoastSource.AI), conclusion.finalLine)
        assertEquals(RoastSource.AI, conclusion.santaMemo?.source)
        assertEquals(4, conclusion.heroLineId)
        assertEquals(gogo.key, conclusion.heroChipKey)
    }

    @Test
    fun `마지막 한 줄만 떨어지면 마지막 한 줄만 대체하고 다음 응답의 마지막 한 줄로 그 자리만 채운다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "피시방 소집 두 번, {rank} 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val first = RoastSheet.EMPTY.absorb(reviewOf(draft), brief, rules)
        assertEquals(listOf(ConclusionDraft.FINAL_LINE_FIELD), first.missingFields())
        assertEquals(RoastText("ㄱㄱ 소집꾼", RoastSource.AI), conclusionOf(first).title)
        assertEquals(RoastSource.FALLBACK, conclusionOf(first).finalLine.source)

        val second = first.absorb(reviewOf(draft.copy(title = "바뀌면 안 되는 칭호", finalLine = "치킨 소집, {rank} 딸깍.")), brief, rules)

        assertTrue(second.isComplete())
        val conclusion = conclusionOf(second)
        assertEquals("ㄱㄱ 소집꾼", conclusion.title.text)
        assertEquals(RoastText("치킨 소집, {rank} 딸깍.", RoastSource.AI), conclusion.finalLine)
    }

    @Test
    fun `대표만 떨어지면 대체 대표를 쓰고 칭호와 마지막 한 줄은 작가 것을 지킨다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", null, "night_ratio", "치킨 소집, {rank} 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")
        val review = reviewOf(draft)

        assertEquals(listOf(ConclusionDraft.HERO_FIELD), review.checks.failedFields())
        val conclusion = conclusionOf(RoastSheet.EMPTY.absorb(review, brief, rules))
        assertEquals(RoastSource.AI, conclusion.title.source)
        assertEquals(RoastSource.AI, conclusion.finalLine.source)
        assertFalse(conclusion.heroChipKey == "night_ratio")
    }

    @Test
    fun `짧은 덱에서 대표 말이 근거 카드 말과 같으면 같은 칩의 남은 줄로 바꿔 끼운다`() {
        val draft = ConclusionDraft("ㄱㄱ 소집꾼", 1, gogo.key, "치킨 소집, {rank} 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")

        val resolved = draft.resolved(brief, cards)

        assertEquals(4, resolved.heroLineId)
        assertTrue(reviewOf(draft).checks.failedFields().isEmpty(), reviewOf(draft).checks.reasonsFor(listOf(ConclusionDraft.FIELD)).toString())
    }

    @Test
    fun `회귀 - 대표가 떨어진 응답의 칭호와 마지막 한 줄은 떨어진 대표 칩이 아니라 실릴 대체 대표로 잰다`() {
        val draft = ConclusionDraft("밤샘 단골", null, "night_ratio", "밤샘 출근, {rank} 딸깍.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎.")

        val checks = reviewOf(draft).checks
        val failed = checks.failedFields()

        assertTrue(ConclusionDraft.HERO_FIELD in failed, failed.toString())
        assertTrue(ConclusionDraft.FINAL_LINE_FIELD in failed, failed.toString())
        assertTrue(checks.toList().first { check -> check.field == ConclusionDraft.TITLE_FIELD }.reasons.any { reason -> "칭호가 이 사람의 버릇" in reason })
    }

    @Test
    fun `두 번째 호출의 칭호와 마지막 한 줄은 첫 호출에서 받아 둔 대표로 잰다`() {
        val first = RoastSheet.EMPTY.absorb(reviewOf(ConclusionDraft("ㄱㄱ 소집 3호", 4, gogo.key, "피시방 소집 두 번, {rank} 딸깍.", "")), brief, rules)
        assertEquals(listOf(ConclusionDraft.TITLE_FIELD, ConclusionDraft.FINAL_LINE_FIELD), first.missingFields())
        assertEquals(4, first.keptConclusion().hero?.heroLineId)

        val nightly = reviewOf(ConclusionDraft("밤샘 단골", null, "night_ratio", "밤샘 출근, {rank} 딸깍.", ""), first)
        assertTrue(titleReasonsOf(nightly).any { reason -> "칭호가 이 사람의 버릇" in reason }, titleReasonsOf(nightly).toString())
        val fitting = reviewOf(ConclusionDraft("피시방 소집꾼", null, "night_ratio", "피시방 소집, {rank} 딸깍.", ""), first)
        assertTrue(titleReasonsOf(fitting).isEmpty(), titleReasonsOf(fitting).toString())

        val second = first.absorb(fitting, brief, rules)
        assertTrue(second.isComplete())
        val conclusion = conclusionOf(second)
        assertEquals(4, conclusion.heroLineId)
        assertEquals("피시방 소집꾼", conclusion.title.text)
        val kept = assertNotNull(first.rewriteFor(nightly).kept)
        assertEquals(4, kept.heroLineId)
        assertEquals(gogo.key, kept.heroChipKey)
    }

    @Test
    fun `산타의 한마디가 받아 둔 마지막 한 줄과 같은 펀치를 쓰면 벌점만 받고 그대로 실린다`() {
        val first = RoastSheet.EMPTY.absorb(reviewOf(ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "치킨 소집, {rank} 딸깍.", "")), brief, rules)
        val clashing = reviewOf(ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "피시방 소집 두 번, {rank} 딸깍.", "'ㄱㄱ' 한마디면 판 열림, 딸깍."), first)
        val memo = clashing.checks.toList().first { check -> check.field == ConclusionDraft.MEMO_FIELD }
        assertTrue(memo.passed && memo.penalty() > 0, memo.toString())

        val mixed = RoastSheet(null, cards, true, ConclusionParts(finalLine = "치킨 소집, {rank} 딸깍.", memo = "'ㄱㄱ' 한마디면 판 열림, 딸깍."))
        assertEquals(RoastSource.AI, assertNotNull(conclusionOf(mixed).santaMemo).source)
        val calm = RoastSheet(null, cards, true, ConclusionParts(finalLine = "치킨 소집, {rank} 딸깍.", memo = "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎."))
        assertEquals(RoastSource.AI, assertNotNull(conclusionOf(calm).santaMemo).source)
    }

    @Test
    fun `짧은 덱은 받아 둔 대표 말 줄을 근거 카드와 대체 근거 카드에 다시 쓰지 않는다`() {
        val kept = ConclusionParts(hero = ConclusionDraft("", 4, gogo.key, ""))
        val reused = EvidenceDrafts(listOf(EvidenceDraft("reason", 4, gogo.key, "피시방소집상", "피시방 'ㄱㄱ'로 소집함. 다들 바로 열림.")))
        val output = RoastOutput(VERDICT, reused, ConclusionDraft("", null, null, ""))

        val reasons = RoastChecks.of(output, brief, rules, keptConclusion = kept).reasonsFor(listOf(EvidenceDrafts.FIELD))

        assertTrue(reasons.any { reason -> reason.contains("받아 둔 대표 말과 같은 line_id(4)") }, reasons.toString())
        val fallbackCards = brief.fallbackEvidence(fallback, RoastEvidences.EMPTY, setOf(4)).toList()
        assertTrue(fallbackCards.none { card -> card.lineId == 4 }, fallbackCards.toString())
    }

    @Test
    fun `받아 둔 대표 칩이 빈 문자열이면 대체 칭호와 한마디는 대표 사실 칩으로 만든다`() {
        val sheet = RoastSheet(null, cards, true, ConclusionParts(hero = ConclusionDraft("", null, "", "")))

        val conclusion = conclusionOf(sheet)

        assertTrue(conclusion.title.text.isNotBlank())
        assertTrue(assertNotNull(conclusion.santaMemo).text.isNotBlank())
    }

    @Test
    fun `칭호 틀 마지막 한 줄은 실릴 칭호를 품어야 하고 칭호가 떨어지면 함께 떨어진다`() {
        val failedTitle = premiumReview(ConclusionDraft("ㄱㄱ 소집 3호", 4, gogo.key, "올해의 ㄱㄱ 소집 3호는 너야, {rank}.", ""))
        assertTrue(ConclusionDraft.FINAL_LINE_FIELD in failedTitle.checks.failedFields(), failedTitle.checks.failedFields().toString())
        assertTrue(failedTitle.checks.reasonsFor(listOf(ConclusionDraft.FIELD)).any { reason -> reason.contains("칭호 틀 마지막 한 줄은 실릴 칭호를") })

        val paired = premiumReview(ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "올해의 ㄱㄱ 소집꾼은 너야, {rank}.", ""))
        assertTrue(paired.checks.failedFields().none { field -> field.startsWith(ConclusionDraft.FIELD) }, paired.checks.reasonsFor(listOf(ConclusionDraft.FIELD)).toString())
    }

    @Test
    fun `칭호 틀 마지막 한 줄은 다른 호출에서도 받아 둔 칭호와 짝을 이룬다`() {
        val first = RoastSheet.EMPTY.absorb(premiumReview(ConclusionDraft("ㄱㄱ 소집꾼", 4, gogo.key, "올해의 ㄱㄱ 소집꾼은 너야 두 번, {rank}.", "")), premium, rules)
        assertEquals(listOf(ConclusionDraft.FINAL_LINE_FIELD), first.missingFields())

        val other = premiumReview(ConclusionDraft("치킨 소집러", 4, gogo.key, "올해의 치킨 소집러는 너야, {rank}.", ""), first)
        assertTrue(ConclusionDraft.FINAL_LINE_FIELD in other.checks.failedFields(), other.checks.failedFields().toString())
        val same = premiumReview(ConclusionDraft("치킨 소집러", 4, gogo.key, "올해의 ㄱㄱ 소집꾼은 너야, {rank}.", ""), first)
        val done = first.absorb(same, premium, rules)

        assertTrue(done.isComplete())
        val conclusion = assertNotNull(done.toContent(premium, fallback, rules).conclusion)
        assertTrue(conclusion.title.text in conclusion.finalLine.text, conclusion.toString())
    }

    private fun conclusionOf(sheet: RoastSheet): RoastConclusion = assertNotNull(sheet.toContent(brief, fallback, rules).conclusion)

    private fun reviewOf(draft: ConclusionDraft, sheet: RoastSheet = RoastSheet.EMPTY): RoastReview {
        val output = RoastOutput(VERDICT, cards, draft).resolved(brief, sheet.keptEvidence())
        return RoastReview(output, RoastChecks.of(output, brief, rules, sheet.keptEvidence(), sheet.keptConclusion()))
    }

    private fun premiumReview(draft: ConclusionDraft, sheet: RoastSheet = RoastSheet.EMPTY): RoastReview {
        val output = RoastOutput(PREMIUM_VERDICT, cards, draft).resolved(premium, sheet.keptEvidence())
        return RoastReview(output, RoastChecks.of(output, premium, rules, sheet.keptEvidence(), sheet.keptConclusion()))
    }

    /** 90점 이상 구간. 시드 3이면 마지막 한 줄 틀로 칭호 틀('올해의 (칭호)는 너야.')을 받는다. */
    private val premium = briefOf(
        PREMIUM, listOf(gogo, ppalri, metric("night_ratio", 0.41, 99.0)),
        listOf("저녁에 다 같이 ㄱㄱ 치킨 내가 쏜다", "빨리 와 몸풀어야 됨", "빨리빨리 다들 어디임", "오늘 피시방 ㄱㄱ 하실 분"),
        RoastSlots(1, 1, 0), seed = 3, quotes = listOf("ㄱㄱ", "빨리"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true,
    )

    private fun titleReasonsOf(review: RoastReview): List<String> =
        review.checks.toList().filter { check -> check.field == ConclusionDraft.TITLE_FIELD }.flatMap(RoastCheck::reasons)

    companion object {
        private const val PREMIUM = 9300
        private const val PREMIUM_VERDICT = "ㄱㄱ으로 굴뚝 문 통과."
        private const val GIFT = 8000
        private const val VERDICT = "치킨 걸고 ㄱㄱ 싣고 출발, 느좋."
    }
}
