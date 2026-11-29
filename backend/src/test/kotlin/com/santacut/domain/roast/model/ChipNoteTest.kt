package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRoasts
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.PhraseTally
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 7차: 근거 카드 칩 아래 비교 문구(chip_note). 칩이 센 값이 남들과 견줘 어디쯤인지 서버가 숫자로 말한다. */
class ChipNoteTest {
    private val catalog = TestRoasts.catalog
    private val dossier = TestRoasts.dossier

    @Test
    fun `상위·하위 비율이 열 퍼센트 안이면 전국을 붙이고 아니면 중앙값 배수나 비율로 말한다`() {
        assertEquals("전국 상위 8%", ChipNote.ofPercentile(92.3, 3.0))
        assertEquals("전국 상위 1%", ChipNote.ofPercentile(100.0, null))
        assertEquals("남들의 2.4배", ChipNote.ofPercentile(80.0, 2.4))
        assertEquals("남들의 12배", ChipNote.ofPercentile(80.0, 12.3))
        assertEquals("상위 25%", ChipNote.ofPercentile(75.0, 1.2))
        assertEquals("상위 30%", ChipNote.ofPercentile(70.0, null))
        assertEquals("전국 하위 5%", ChipNote.ofPercentile(4.2, 0.1))
        assertEquals("남들의 3분의 1", ChipNote.ofPercentile(20.0, 0.33))
        assertEquals("하위 30%", ChipNote.ofPercentile(30.0, 0.8))
    }

    @Test
    fun `입버릇은 본인 1위면 순위로, 아니면 보통 사람 배수나 말풍선 몇 개 중 하나꼴로 말한다`() {
        assertEquals("단톡방 1위 입버릇", ChipNote.ofPhrase(true, 10, 100, 1.0))
        assertEquals("남들의 5배", ChipNote.ofPhrase(false, 10, 100, 2.0))
        assertEquals("말풍선 10개 중 1개꼴", ChipNote.ofPhrase(false, 10, 100, 8.0))
        assertNull(ChipNote.ofPhrase(false, 1, 1_000, 1.0))
        assertNull(ChipNote.ofPhrase(false, 0, 100, 1.0))
        assertEquals("말풍선 1,234개 중 0번", ChipNote.ofThanks(1_234))
    }

    @Test
    fun `지표 사실의 칩은 백분위와 중앙값 배수로 낸 비교 문구를 지닌다`() {
        assertEquals("전국 상위 1%", metric("night_ratio", 0.41, 99.0).chip.note)
        assertTrue(metric("message_count", 500.0, 20.0).chip.note != null)
        assertNull(catalog.facts.find("peak_hour")?.let { spec -> dossier.metrics.toList().first { metric -> metric.key == spec.key } }?.multipleOf(3.0))
    }

    @Test
    fun `조서 집계로 다시 뽑은 사실 후보는 모든 칩에 비교 문구를 단다`() {
        val stats = TestDossiers.tally(TestDossiers.selves(List(MESSAGES) { index -> LINES[index % LINES.size] }, minutesApart = 3), dossier).stats
        val facts = RoastFacts.candidatesOf(stats.refreshedBy(dossier.phrases), dossier, catalog)

        assertTrue(facts.size() > 0)
        assertTrue(facts.toList().filterNot { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) }.all { fact -> fact.chip.note != null }, facts.toList().toString())
        val top = topPhraseOf(stats)
        facts.find(PhraseFactSpec.KEY_PREFIX + top)?.let { fact -> assertEquals("단톡방 1위 입버릇", fact.chip.note) }
    }

    @Test
    fun `비교 문구가 없는 저장 결과는 같은 chip_key 사실 후보의 문구로 채우고 있는 문구는 지킨다`() {
        val night = metric("night_ratio", 0.41, 99.0)
        val stored = RoastEvidence(EvidenceKind.CUT, null, night.key, night.chip.copy(note = null), null, "새벽출몰상", "새벽마다 방을 깨운다. 알림이 비명이다.", RoastSource.AI)
        val kept = stored.copy(chipKey = "dimension_care_empathy", chip = RoastChip("공감 점수", "40점", "그대로"))
        val filled = RoastEvidences(listOf(stored, kept)).withChipNotes(RoastFacts(listOf(night))).toList()

        assertEquals("전국 상위 1%", filled[0].chip?.note)
        assertEquals("그대로", filled[1].chip?.note)
        assertEquals(stored, RoastEvidences(listOf(stored)).withChipNotes(RoastFacts.EMPTY).toList().single())
    }

    @Test
    fun `비교 문구는 저장 JSON에 칩의 note로 싣고 없으면 싣지 않는다`() {
        val mapper = TestRoasts.mapper

        assertTrue(mapper.writeValueAsString(RoastChip("새벽 출몰률", "41%", "전국 상위 1%")).contains("\"note\":\"전국 상위 1%\""))
        assertTrue(!mapper.writeValueAsString(RoastChip("새벽 출몰률", "41%")).contains("note"))
        assertNull(mapper.readValue("""{"label":"새벽 출몰률","value":"41%"}""", RoastChip::class.java).note)
    }

    private fun topPhraseOf(stats: DossierStats): String? =
        (stats.words.phrasesDistinct.toList() + stats.words.phrasesFrequent.toList()).maxByOrNull(PhraseTally::count)?.key

    companion object {
        private const val MESSAGES = 150
        private val LINES = listOf("내일 저녁 ㄱ?", "ㅋㅋㅋㅋㅋㅋㅋ 이거 웃기다", "언제 볼까?", "ㄱㄱ 바로 출발", "새벽인데 안 자?")
    }
}
