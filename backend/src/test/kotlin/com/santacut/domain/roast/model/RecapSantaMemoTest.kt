package com.santacut.domain.roast.model

import com.santacut.TestRoastAnswers.chipWordOf
import com.santacut.TestRoastAnswers.habitMessages
import com.santacut.TestRoastAnswers.heroOf
import com.santacut.TestRoastAnswers.review
import com.santacut.TestRoastAnswers.validJson
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftVerdict
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 리캡 7차: 결론 카드의 산타의 한마디(santa_memo). 대표 버릇을 받아 한 해를 묶는 40자 이하 맺음말이다. */
class RecapSantaMemoTest {
    private val catalog = TestRoasts.catalog
    private val rules = catalog.rules
    private val fallback = catalog.fallback
    private val brief = TestRoasts.brief(habitMessages())

    @Test
    fun `대표 버릇 낱말을 넣은 한마디는 통과하고 결론과 함께 작가 문장으로 저장한다`() {
        val review = review(brief, validJson(brief))
        val content = RoastSheet.EMPTY.absorb(review, brief, rules).toContent(brief, fallback, rules)

        assertTrue(review.checks.passed(ConclusionDraft.MEMO_FIELD), review.checks.reasonsFor(listOf(ConclusionDraft.MEMO_FIELD)).toString())
        val memo = assertNotNull(content.conclusion?.santaMemo)
        assertEquals(RoastSource.AI, memo.source)
        assertTrue(memo.text.contains(chipWordOf(brief, heroOf(brief).second)))
    }

    @Test
    fun `숫자·글자 수 초과 한마디는 떨어지고 칭찬 뒤집기 말·대표 버릇과 겹치지 않는 한마디는 벌점만 받는다`() {
        val word = chipWordOf(brief, heroOf(brief).second)
        listOf(
            "내년에도 $word 세 번 보이면 산타가 먼저 알아본다." to "숫자 표현",
            "내년에도 $word 보이면 산타가 제일 먼저 알아보고 수첩 맨 앞장에 붙여서 오래오래 기억해 둔다." to "글자 수",
        ).forEach { (memo, reason) ->
            val checks = review(brief, validJson(brief, santaMemo = memo)).checks
            assertFalse(checks.passed(ConclusionDraft.MEMO_FIELD), memo)
            assertTrue(checks.reasonsFor(listOf(ConclusionDraft.MEMO_FIELD)).any { found -> found.contains(reason) }, memo)
        }
        listOf(
            "$word 보이면 산타가 웃는다 근데 조금 지친다." to "칭찬 뒤집기 말",
            "눈사람이 녹기 전에 굴뚝 청소부터 끝내야 한다." to "일반론",
        ).forEach { (memo, reason) ->
            val check = review(brief, validJson(brief, santaMemo = memo)).checks.toList().first { found -> found.field == ConclusionDraft.MEMO_FIELD }
            assertTrue(check.passed && check.reasons.any { found -> found.contains(reason) }, check.toString())
        }
    }

    @Test
    fun `한마디만 떨어지면 결론은 받고 한마디는 대표 버릇으로 만든 대체 문장을 쓴다`() {
        val review = review(brief, validJson(brief, santaMemo = "눈사람이 녹기 전에 굴뚝 청소 3번 끝내야 한다."))
        val sheet = RoastSheet.EMPTY.absorb(review, brief, rules)
        val content = sheet.toContent(brief, fallback, rules)

        assertFalse(ConclusionDraft.FIELD in sheet.missingFields())
        assertEquals(RoastSource.AI, content.conclusion?.title?.source)
        val memo = assertNotNull(content.conclusion?.santaMemo)
        assertEquals(RoastSource.FALLBACK, memo.source)
        assertEquals(emptyList(), TextProblems.of(memo.text, RoastTextKind.SANTA_MEMO, brief, rules).toList(), memo.text)
    }

    @Test
    fun `대체 한마디는 모든 칩의 버릇으로 만들어도 검증 규칙을 지키고 그 칩과 낱말을 나눈다`() {
        val texts = catalog.facts.toList().map { spec -> spec.key to listOf(spec.chipLabel, spec.meaning) + spec.topics } +
            listOf("dimension_care_empathy" to listOf("공감 점수"), ThanksFactSpec.KEY to listOf("'고마워'", catalog.thanks.meaning))
        texts.forEach { (key, chipTexts) ->
            listOf(0, 1, 2).forEach { seed ->
                val memo = fallback.memoOf(key, RoastChip(chipTexts.first(), "1번"), seed, chipTexts)
                assertEquals(emptyList(), TextProblems.of(memo, RoastTextKind.SANTA_MEMO, brief, rules).toList(), "$key $memo")
                val habits = fallback.chips.find(key)?.habits?.allFilled(null).orEmpty()
                assertTrue(habits.any(memo::contains), "$key $memo")
            }
        }
        val phraseMemo = fallback.memoOf(PhraseFactSpec.KEY_PREFIX + "ppalri", RoastChip("'빨리'", "84번"), 0, listOf("'빨리'"))
        assertTrue(phraseMemo.contains("빨리"), phraseMemo)
        assertFalse(fallback.memoOf(null, null, 0, emptyList()).contains(CopyTemplates.PHRASE))
    }

    @Test
    fun `이 필드 전에 저장한 결론은 덱에 실을 때 대표 칩으로 만든 대체 한마디로 채운다`() {
        val gift = GiftVerdict(TestRoasts.GIFT_SCORE)
        val hero = RoastEvidence(EvidenceKind.REASON, 1, "question_ratio", RoastChip("물음표 살포율", "34%"), "언제 볼까?", "질문세례상", "물음표로 판을 깐다. 다들 답하느라 바빴다.", RoastSource.AI)
        val old = RoastContent.fallbackOf(gift, fallback).let { content ->
            content.copy(evidence = RoastEvidences(listOf(hero)), conclusion = fallback.conclusionOf(gift.grade(), hero, plain = false))
        }

        val memo = assertNotNull(old.forDeck(gift, TestRoasts.MIXED, fallback).conclusion?.santaMemo)

        assertEquals(RoastSource.FALLBACK, memo.source)
        assertTrue(memo.text.contains("물음표"), memo.text)
        assertEquals(memo, old.forDeck(gift, TestRoasts.MIXED, fallback).conclusion?.santaMemo)
    }

    @Test
    fun `한마디 필드가 없는 옛 결과의 대체 문장 수 셈은 한마디를 문장으로 세지 않는다`() {
        val gift = GiftVerdict(TestRoasts.GIFT_SCORE)
        val old = RoastContent.fallbackOf(gift, fallback)

        assertEquals(null, old.conclusion?.santaMemo)
        assertFalse(old.hasAiText())
        assertEquals(2, old.conclusion?.textCount())
    }
}
