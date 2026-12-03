package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 12차(작가 프롬프트 17판) 대체 문장 빈칸 채우기. 11차 실측에서 말풍선 '400장 중에 고른 게 이거면 노답…'의 '중에'가 틀 빈칸에 들어가
 * '중에 꺼낸 말풍선은 산타가 캡처함.'이 나갔다. 빈칸 값이 깨끗한 명사가 아니면 틀을 쓰지 않고, 모든 대체 틀이 조사·조각으로 시작하거나 빈칸을 남기지 않는지 본다.
 */
class RecapRound12FallbackTest {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `조사가 붙은 의존 명사나 조각이나 빈 값은 말풍선 틀 빈칸에 넣지 않는다`() {
        listOf("중에", "", " ", "중", "때는", "거", "에서", "한테만", "가자요", "고기국수먹으러감", "(이름)", "노답…").forEach { word ->
            EvidenceKind.entries.forEach { kind -> assertNull(fallback.quotedLineOf(kind, word, 0, emptyList()), "$kind '$word'") }
        }
    }

    @Test
    fun `깨끗한 명사를 넣은 말풍선 틀은 빈칸이 남지 않고 조사로 시작하지 않는다`() {
        listOf("소고기", "피시방", "고양이", "프레임").forEach { word ->
            fallback.quoted.forEach { (kind, templates) ->
                templates.toList().forEachIndexed { index, _ ->
                    val line = fallback.quotedLineOf(EvidenceKind.entries.first { entry -> entry.key == kind }, word, index, emptyList())
                    assertTrue(line != null && isClean(line), "$kind $index → $line")
                }
            }
        }
    }

    @Test
    fun `모든 대체 틀은 입버릇을 넣으면 빈칸이 남지 않고 조사나 조각으로 시작하지 않는다`() {
        val chipTemplates = fallback.chips.toList().flatMap { copy ->
            listOfNotNull(copy.reason, copy.cut, copy.keep, copy.mildCut, copy.lowReason, copy.lowCut)
                .flatMap { evidence -> evidence.labels.toList() + evidence.lines.toList() + evidence.punches.toList() } + copy.titles.toList() + copy.habits.toList() +
                copy.lowTitles.toList() + copy.lowHabits.toList()
        }
        val evidenceTemplates = fallback.evidence.values.flatMap { evidence -> evidence.labels.toList() + evidence.lines.toList() + evidence.punches.toList() }
        val nitpick = fallback.nitpick?.let { copy -> copy.labels.toList() + copy.lines.toList() }.orEmpty()
        assertTrue(nitpick.isNotEmpty(), "굳이 하나 꼽자면 문구가 있어야 한다")
        val templates = fallback.quoted.values.flatMap(CopyTemplates::toList) + fallback.memos.toList() + fallback.allBandTexts() + chipTemplates + evidenceTemplates + nitpick
        templates.forEach { template ->
            val line = template.replace(CopyTemplates.PHRASE, "'노답'")
            assertTrue(isClean(line), "$template → $line")
        }
    }

    @Test
    fun `말풍선 앞 낱말이 의존 명사와 조사면 대체 카드 한 줄은 그 조각을 넣지 않는다`() {
        val brief = briefOf(GIFT, listOf(phrase("nodap", "노답", "34번")), listOf("400장 중에 고른 게 이거면 노답이지"), RoastSlots(0, 1, 0), transcript = true)
        val card = RoastEvidence(EvidenceKind.CUT, 1, "phrase_nodap", null, "400장 중에 고른 게 이거면 노답…", "노답판정상", "노답 소리가 산타 귀에 걸림.", RoastSource.FALLBACK)
        val line = brief.withQuoteWords(RoastEvidences(listOf(card)), fallback, rules).toList().single().line

        assertFalse(line.startsWith("중에"), line)
        assertTrue(isClean(line), line)
    }

    /** 빈칸 표시가 남지 않았고, 첫 낱말이 조사나 의존 명사 조각으로 시작하지 않는지. */
    private fun isClean(line: String): Boolean {
        val first = line.trimStart().substringBefore(' ')
        return '{' !in line && '}' !in line && line.isNotBlank() && first !in FRAGMENTS && FRAGMENT_HEADS.none(first::startsWith)
    }

    companion object {
        private const val GIFT = 7600
        private val FRAGMENTS = setOf("중에", "중", "때", "때는", "거", "게", "에", "을", "를", "은", "는", "가", "도", "만", "로", "의")
        private val FRAGMENT_HEADS = listOf("에서", "에게", "한테", "으로", "부터", "까지", "처럼")
    }
}
