package com.santacut.domain.roast.model

import com.santacut.TestRoastAnswers.evidenceOf
import com.santacut.TestRoastAnswers.habitMessages
import com.santacut.TestRoastAnswers.lineFor
import com.santacut.TestRoastAnswers.finalLineFor
import com.santacut.TestRoastAnswers.heroOf
import com.santacut.TestRoastAnswers.review
import com.santacut.TestRoastAnswers.slangFor
import com.santacut.TestRoastAnswers.validJson
import com.santacut.TestRoastAnswers.verdictLineFor
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftGrade
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 통과한 묶음 모으기, 다시 쓰기 요청, 구간별 대체 문장과 칩 통계 카드 채우기. */
class RoastSheetTest {
    private val brief = TestRoasts.brief(habitMessages())
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback
    private val keptVerdict = verdictLineFor(brief)

    @Test
    fun `통과한 묶음은 지키고 떨어진 묶음만 다시 쓰기 요청에 사유와 함께 싣는다`() {
        val first = review(brief, validJson(brief, title = "두 배 장인"))
        val sheet = RoastSheet.EMPTY.absorb(first, brief, rules)

        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), sheet.missingFields())
        val rewrite = sheet.rewriteFor(first)
        assertEquals(listOf(ConclusionDraft.TITLE_FIELD), rewrite.fields)
        assertTrue(rewrite.reasons.any { reason -> reason.startsWith("conclusion.title title: 숫자 표현") })

        val finalLine = finalLineFor(brief, heroOf(brief).second, keptVerdict)
        val fixed = sheet.absorb(review(brief, validJson(brief, verdictLine = "바뀌면 안 되는 한 줄이다.", finalLine = finalLine)), brief, rules)
        assertTrue(fixed.isComplete())
        val content = fixed.toContent(brief, fallback, rules)
        assertEquals(RoastText(keptVerdict, RoastSource.AI), content.verdictLine)
        assertEquals(0, content.fallbackCount())
    }

    @Test
    fun `대표와 산타의 한마디만 비었으면 고쳐 쓰기를 부르지 않고 판정 한 줄이나 칭호나 마지막 한 줄이 비면 부른다`() {
        val filled = ConclusionParts(title = "수다꾼", finalLine = "마지막 한 줄")
        val onlyHeroAndMemo = RoastSheet(keptVerdict, EvidenceDrafts.EMPTY, true, filled, memoWanted = true)

        assertEquals(listOf(ConclusionDraft.HERO_FIELD, ConclusionDraft.MEMO_FIELD), onlyHeroAndMemo.missingFields())
        assertFalse(onlyHeroAndMemo.needsRepair())
        assertTrue(RoastSheet(null, EvidenceDrafts.EMPTY, true, filled).needsRepair())
        assertTrue(RoastSheet(keptVerdict, EvidenceDrafts.EMPTY, false, filled).needsRepair())
        assertTrue(RoastSheet(keptVerdict, EvidenceDrafts.EMPTY, true, filled.copy(title = null)).needsRepair())
        assertTrue(RoastSheet(keptVerdict, EvidenceDrafts.EMPTY, true, filled.copy(finalLine = null)).needsRepair())
    }

    @Test
    fun `통과한 근거 카드에는 서버가 본인 말풍선과 칩을 채운다`() {
        val content = RoastSheet.EMPTY.absorb(review(brief, validJson(brief)), brief, rules).toContent(brief, fallback, rules)
        val first = content.evidence.toList().first()
        val chosen = evidenceOf(brief).first()

        assertEquals(EvidenceKind.REASON, first.kind)
        assertEquals(brief.quoteOf(chosen["line_id"] as Int), first.quote)
        assertEquals(brief.chipOf(chosen["chip_key"] as String), first.chip)
        assertEquals(chosen["label"], first.label)
        assertEquals(heroOf(brief).second, content.conclusion?.heroChipKey)
    }

    @Test
    fun `근거 카드 한 장이 떨어져도 통과한 카드는 남기고 다시 쓰기로 그 자리만 채운다`() {
        val broken = evidenceOf(brief).mapIndexed { index, card -> if (index == 1) card + ("line" to "물음표를 세 번 보냈다.") else card }
        val first = review(brief, validJson(brief, evidence = broken))
        val sheet = RoastSheet.EMPTY.absorb(first, brief, rules)

        assertEquals(listOf(EvidenceDrafts.FIELD), sheet.missingFields())
        val partial = sheet.toContent(brief, fallback, rules).evidence.toList()
        assertEquals(brief.slots.total(), partial.size)
        assertEquals(brief.slots.total() - 1, partial.count { card -> card.source == RoastSource.AI })
        assertEquals(EvidenceKind.REASON, partial.single { card -> card.source == RoastSource.FALLBACK }.kind)

        val fixed = sheet.absorb(review(brief, validJson(brief)), brief, rules)
        assertTrue(fixed.isComplete())
        val cards = fixed.toContent(brief, fallback, rules).evidence.toList()
        assertTrue(cards.all { card -> card.source == RoastSource.AI })
        assertEquals(evidenceOf(brief).map { card -> card["line_id"] }.toSet(), cards.map(RoastEvidence::lineId).toSet())
    }

    @Test
    fun `통계 카드의 점수 깎인 말은 나쁜 쪽 칩만 쓰고 고마워 칩은 한 장까지 다른 칩 뒤에 쓴다`() {
        listOf(brief, TestRoasts.brief(habitMessages(), TestRoasts.COAL_SCORE)).forEach { target ->
            val cuts = target.fallbackEvidence(fallback).toList().filter { card -> card.kind == EvidenceKind.CUT }

            assertTrue(cuts.all { card -> target.directionOf(card.chipKey)?.allows(EvidenceKind.CUT) == true }, cuts.toString())
            assertTrue(cuts.count { card -> card.chipKey == ThanksFactSpec.KEY } <= 1)
            assertTrue(cuts.dropLastWhile { card -> card.chipKey == ThanksFactSpec.KEY }.none { card -> card.chipKey == ThanksFactSpec.KEY })
        }
    }

    @Test
    fun `작가 근거가 비어 통과해도 근거 카드가 모자라면 항목 점수보다 칩 통계 카드로 먼저 채운다`() {
        val quiet = RoastBrief(
            brief.verdict, brief.facts, RoastQuotes.EMPTY, RoastTopics.EMPTY, RoastLines.EMPTY, BlockedWords.EMPTY,
            slots = RoastSlots.NONE, statSlots = brief.slots,
        )
        val writerless = RoastSheet.EMPTY.toContent(quiet, fallback, rules).evidence.toList()
        val written = RoastSheet(null, EvidenceDrafts.EMPTY, true).toContent(quiet, fallback, rules).evidence.toList()

        val filled = written.filterNot { card -> card.kind == EvidenceKind.CUT }
        assertEquals(RoastEvidences.MIN_CARDS, filled.size)
        assertEquals(writerless.take(RoastEvidences.MIN_CARDS).map(RoastEvidence::chipKey), filled.map(RoastEvidence::chipKey))
        assertTrue(written.size - filled.size <= 1, "13차: 선물 덱은 '굳이 하나 꼽자면' 깎인 말 한 장을 더할 수 있다 $written")
        assertTrue(written.none { card -> card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) })
    }

    @Test
    fun `읽을 수 없는 응답은 아무것도 채우지 않는다`() {
        val sheet = RoastSheet.EMPTY.absorb(review(brief, "not json"), brief, rules)

        assertEquals(2 + ConclusionDraft.PART_FIELDS.size, sheet.missingFields().size)
    }

    @Test
    fun `끝까지 빈 묶음은 구간별 고정 문장과 칩 통계 카드로 채운다`() {
        val content = RoastSheet.EMPTY.toContent(brief, fallback, rules)
        val band = fallback.bandOf(GiftGrade.of(TestRoasts.GIFT_SCORE))

        assertEquals(FULL_SLOTS, brief.slots.total())
        assertEquals(FULL_SLOTS, content.evidence.size(), content.evidence.toList().toString())
        assertTrue(content.evidence.toList().all { card -> card.chip != null && card.source == RoastSource.FALLBACK })
        assertTrue(content.evidence.toList().none { card -> card.chipKey.startsWith("phrase_") && card.quote == null }, "입버릇 통계 카드는 말풍선 없이 싣지 않는다")
        val quoted = content.evidence.toList().filter { card -> card.quote != null }
        assertTrue(quoted.map(RoastEvidence::chipKey).containsAll(listOfNotNull(brief.quoteCutKey())), quoted.toString())
        assertTrue(quoted.all { card -> brief.quoteFits(card.chipKey, assertNotNull(card.lineId)) }, quoted.toString())
        val hero = assertNotNull(content.evidence.hero(brief.heroKey()))
        assertEquals(hero.chip, content.conclusion?.heroChip)
        assertEquals(fallback.titleOf(hero.chipKey, assertNotNull(hero.chip), brief.seed), content.conclusion?.title?.text)
        assertFalse(content.conclusion?.title?.text == band.title)
        val habit = assertNotNull(fallback.habitOf(hero.chipKey, assertNotNull(hero.chip), brief.seed))
        val punch = assertNotNull(brief.verdictPunch)
        val filled = assertNotNull(punch.filledWith(habit, hero.chip?.quotedPhrase(), content.conclusion?.title?.text))
        val expected = if (punch.isWorn(rules)) band.plainVerdictLine(habit) else filled
        assertEquals(RoastText(expected, RoastSource.FALLBACK), content.verdictLine)
        assertFalse(rules.isWornIn(content.verdictLine.text), "대체 판정 한 줄은 닳은 끝말을 쓰지 않는다")
        assertFalse(content.verdictLine.text == brief.verdictPunch?.fallback)
        assertEquals(RoastSource.FALLBACK, content.conclusion?.santaMemo?.source)
    }

    @Test
    fun `작가 문장과 합쳐 덱 전체 유행어가 상한을 넘으면 유행어 없는 고정 문장을 쓴다`() {
        val slangy = evidenceOf(brief).mapIndexed { index, card ->
            if (index < SLANG_CARDS) card + ("line" to lineFor(brief, card["chip_key"] as String, slang = slangFor(index), index = index)) else card
        }
        val sheet = RoastSheet.EMPTY.absorb(review(brief, validJson(brief, verdictLine = "숫자 7 넣은 줄.", evidence = slangy)), brief, rules)

        val content = sheet.toContent(brief, fallback, rules)

        val heroKey = assertNotNull(content.conclusion?.heroChipKey)
        val habit = fallback.habitOf(heroKey, assertNotNull(brief.chipOf(heroKey)), brief.seed)
        assertEquals(fallback.bandOf(GiftGrade.of(TestRoasts.GIFT_SCORE)).plainVerdictLine(habit), content.verdictLine.text)
        assertEquals(0, rules.slangCountIn(content.verdictLine.text))
    }

    @Test
    fun `본인 줄과 칩이 없으면 슬롯이 없고 저장할 때 덱에 실을 항목 점수 카드로 최소 장수를 채운다`() {
        val empty = TestRoasts.brief(emptyList())

        assertEquals(RoastSlots.NONE, empty.slots)
        val content = RoastSheet.EMPTY.toContent(empty, fallback, rules)
        assertEquals(RoastEvidences.MIN_CARDS, content.evidence.size())
        assertTrue(content.evidence.toList().all { card -> card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) })
    }

    companion object {
        /** 덱 상한(세 개)을 채우는 유행어 든 근거 카드 수. */
        private const val SLANG_CARDS = 3

        /** [habitMessages] 선물 덱의 근거 카드 슬롯 수(이유 둘, 깎인 말 둘). */
        private const val FULL_SLOTS = 4
    }
}
