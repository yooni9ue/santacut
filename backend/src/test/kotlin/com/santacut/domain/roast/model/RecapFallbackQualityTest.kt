package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.COAL
import com.santacut.TestRecapFacts.COAL_SLOTS
import com.santacut.TestRecapFacts.PUSHER_LINES
import com.santacut.TestRecapFacts.ROASTER_LINES
import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapFacts.pusherFacts
import com.santacut.TestRecapFacts.roasterFacts
import com.santacut.TestRecapFacts.thanks
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 리캡 6차 심사 지적 4·5: 대체 근거 카드의 질과 영역 태그, 고마워 0번 순서. 5차 실측에서 organizer 이유 카드는 고맙다는 본인 말이 있는데도
 * 말풍선 없이 ''고마워' 75번'만 띄웠고, 대체 문구는 ''추천' 소리는 봐준다'·''했어?' 소리는 봐준다'처럼 같은 꼴로 찍혔다.
 * 본인 말 깎인 말 카드는 영역 태그가 비었고, nightowl 덱은 '고마워' 0번이 깎인 말 둘째 자리에 왔다.
 */
class RecapFallbackQualityTest {
    private val catalog = TestRoasts.catalog
    private val fallback = catalog.fallback
    private val rules = catalog.rules
    private val pusher = briefOf(COAL, pusherFacts(), PUSHER_LINES)

    @Test
    fun `회귀 - 대체 이유 카드는 통계 칩보다 본인 말풍선을 붙일 수 있는 좋은 버릇 칩을 먼저 쓰고 그 말풍선을 붙인다`() {
        val organizer = briefOf(GIFT, listOf(metric("active_days", 247.0, 80.0), phrase("gomawo", "고마워", "75번")), listOf(THANKS_LINE), RoastSlots(1, 0, 0))

        val card = organizer.fallbackEvidence(fallback).toList().single()

        assertEquals(PhraseFactSpec.KEY_PREFIX + "gomawo", card.chipKey)
        assertEquals(THANKS_LINE, card.quote)
        assertEquals(1, card.lineId)
    }

    @Test
    fun `대체 카드는 다른 카드가 이미 말한 버릇을 다시 쓰지 않는다`() {
        val kind = metric("kind_words_density", 50.0, 99.0)
        val gomawo = phrase("gomawo", "고마워", "75번").copy(topicKey = kind.group)
        val organizer = briefOf(GIFT, listOf(kind, gomawo, metric("active_days", 247.0, 80.0)), slots = RoastSlots(2, 0, 0))

        val keys = organizer.fallbackEvidence(fallback).toList().map(RoastEvidence::chipKey)

        assertEquals(listOf("kind_words_density", "active_days"), keys)
    }

    @Test
    fun `회귀 - 칩마다 한 줄 후보가 셋 이상이고 시드마다 다른 꼴을 고른다`() {
        fallback.chips.toList().forEach { copy ->
            listOfNotNull(copy.reason, copy.cut, copy.keep, copy.mildCut).forEach { evidence ->
                assertTrue(evidence.lineCount() >= ChipCopy.MIN_LINES, "${copy.keys} ${copy.prefix}")
            }
        }
        val chucheon = phraseChip("chucheon", "추천")
        val lines = (0 until ChipCopy.MIN_LINES).map { seed -> fallback.evidenceOf(EvidenceKind.KEEP, 0, chucheon, seed = seed).line }

        assertEquals(ChipCopy.MIN_LINES, lines.toSet().size, lines.toString())
        assertFalse(
            fallback.evidenceOf(EvidenceKind.KEEP, 0, chucheon, seed = 0).line.replace("추천", "") ==
                fallback.evidenceOf(EvidenceKind.KEEP, 0, phraseChip("haeteo_q", "했어?"), seed = 1).line.replace("했어?", ""),
        )
    }

    @Test
    fun `회귀 - 본인 말 깎인 말 카드도 칩의 영역 항목으로 영역 태그를 단다`() {
        val quoted = assertNotNull(EvidenceDraft("cut", 2, PhraseFactSpec.KEY_PREFIX + "ppalri", "재촉연사상", "빨리 소리로 방을 몬다. 포장지가 모자라다.").toEvidence(pusher))
        val either = assertNotNull(EvidenceDraft("cut", 5, PhraseFactSpec.KEY_PREFIX + "haeteo_q", "숙제검사상", "숙제 검사를 또 한다. 리본이 풀렸다.").toEvidence(pusher))
        val roaster = briefOf(COAL, roasterFacts(), ROASTER_LINES)
        val keep = assertNotNull(EvidenceDraft("keep", 1, PhraseFactSpec.KEY_PREFIX + "mwoim", "옷평가상", "뭐임 한마디는 봐준다. 루돌프가 놀랐다.").toEvidence(roaster))

        assertEquals(RESPECT, quoted.dimension)
        assertEquals(RESPECT, either.dimension)
        assertEquals(catalog.phrase.praiseDimension, keep.dimension)
        assertEquals(RESPECT, pusher.fallbackEvidence(fallback).toList().first(RoastEvidence::isQuotedPhraseCut).dimension)
    }

    @Test
    fun `회귀 - 고마워 0번은 같은 종류 카드 가운데 언제나 맨 뒤다`() {
        val nightowl = briefOf(COAL, listOf(metric("night_ratio", 0.65, 99.0), phrase("beolsseo", "벌써", "42번"), thanks()), NIGHTOWL_LINES, COAL_SLOTS)
        val drafts = EvidenceDrafts(
            listOf(
                EvidenceDraft("cut", null, "night_ratio", "새벽활동상", "깊은 새벽에 유독 자주 온다. 양말이 흔들린다."),
                EvidenceDraft("cut", null, ThanksFactSpec.KEY, "감사기근상", "고맙다는 표현이 전무하다. 썰매 종이 울린다."),
                EvidenceDraft("cut", 1, PhraseFactSpec.KEY_PREFIX + "beolsseo", "벌써타령상", "벌써 세시라며 매번 깬다. 트리 전구가 깜빡인다."),
            ),
        )

        val kept = EvidenceDrafts.EMPTY.absorbed(drafts, passedChecks(drafts.size()), nightowl, rules).kept
        val cuts = kept.toEvidences(nightowl).toList().filter { card -> card.kind == EvidenceKind.CUT }.map(RoastEvidence::chipKey)

        assertEquals(ThanksFactSpec.KEY, cuts.last(), cuts.toString())
        assertEquals(3, cuts.size)
    }

    private fun phraseChip(key: String, display: String): RoastChipFact =
        RoastChipFact(PhraseFactSpec.KEY_PREFIX + key, RoastChip(catalog.phrase.chipLabel.replace(PhraseFactSpec.QUOTE, display), "43번"))

    private fun passedChecks(count: Int): RoastChecks = RoastChecks((0 until count).map { index -> RoastCheck(EvidenceDrafts.fieldOf(index), emptyList()) })

    companion object {
        private const val GIFT = 7671
        private const val RESPECT = "respectful_communication"
        private const val THANKS_LINE = "다들 오늘 고마워 진짜"

        /** 합성 nightowl의 본인 말풍선. */
        private val NIGHTOWL_LINES = listOf("헐 벌써 세시네", "이거 레전드다 진짜", "야식 뭐 먹지")
    }
}
