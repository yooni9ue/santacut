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
    fun `회귀 - 손으로 정한 기준 분포라 전국을 붙이지 않고 보통 사람과 견준 비율이나 중앙값 배수로 말한다`() {
        assertEquals("상위 8%급", ChipNote.ofPercentile(92.3, 3.0))
        assertEquals("상위 1%급", ChipNote.ofPercentile(100.0, null))
        assertEquals("남들의 2.4배", ChipNote.ofPercentile(80.0, 2.4))
        assertEquals("남들의 12배", ChipNote.ofPercentile(80.0, 12.3))
        assertEquals("상위 25%급", ChipNote.ofPercentile(75.0, 1.2))
        assertEquals("상위 30%급", ChipNote.ofPercentile(70.0, null))
        assertEquals("하위 5%급", ChipNote.ofPercentile(4.2, 0.1))
        assertEquals("하위 30%급", ChipNote.ofPercentile(30.0, 0.8))
        listOf(92.3, 50.0, 4.2, 20.0).forEach { percentile -> assertTrue("전국" !in ChipNote.ofPercentile(percentile, 0.3)) }
    }

    @Test
    fun `N분의 1은 내림하고 스무분의 일보다 작으면 비율로 말한다`() {
        assertEquals("남들의 3분의 1", ChipNote.ofPercentile(20.0, 0.33))
        assertEquals("남들의 2분의 1", ChipNote.ofPercentile(20.0, 0.45))
        assertEquals("남들의 20분의 1", ChipNote.ofPercentile(20.0, 0.05))
        assertEquals("하위 20%급", ChipNote.ofPercentile(20.0, 0.04))
    }

    @Test
    fun `입버릇은 본인이 가장 많이 친 말이면 내 최다 입버릇으로, 아니면 보통 사람 배수나 말풍선 몇 개 중 하나꼴로 말한다`() {
        assertEquals("내 최다 입버릇", ChipNote.ofPhrase(true, 10, 100, 1.0))
        assertEquals("남들의 5배", ChipNote.ofPhrase(false, 10, 100, 2.0))
        assertEquals("말풍선 10개 중 1개꼴", ChipNote.ofPhrase(false, 10, 100, 8.0))
        assertNull(ChipNote.ofPhrase(false, 1, 1_000, 1.0))
        assertNull(ChipNote.ofPhrase(false, 0, 100, 1.0))
        assertEquals("말풍선 1,234개 중 0번", ChipNote.ofThanks(1_234))
    }

    @Test
    fun `지표 사실의 칩은 백분위와 중앙값 배수로 낸 비교 문구를 지닌다`() {
        assertEquals("상위 1%급", metric("night_ratio", 0.41, 99.0).chip.note)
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
        facts.find(PhraseFactSpec.KEY_PREFIX + top)?.let { fact -> assertEquals("내 최다 입버릇", fact.chip.note) }
    }

    @Test
    fun `비교 문구가 없는 저장 결과는 같은 chip_key 사실 후보의 문구로 채우고 있는 문구는 지킨다`() {
        val night = metric("night_ratio", 0.41, 99.0)
        val stored = RoastEvidence(EvidenceKind.CUT, null, night.key, night.chip.copy(note = null), null, "새벽출몰상", "새벽마다 방을 깨운다. 알림이 비명이다.", RoastSource.AI)
        val kept = stored.copy(chipKey = "dimension_care_empathy", chip = RoastChip("공감 점수", "40점", "그대로"))
        val filled = RoastEvidences(listOf(stored, kept)).withChipNotes(RoastFacts(listOf(night))).toList()

        assertEquals("상위 1%급", filled[0].chip?.note)
        assertEquals("그대로", filled[1].chip?.note)
        assertEquals(stored, RoastEvidences(listOf(stored)).withChipNotes(RoastFacts.EMPTY).toList().single())
    }

    @Test
    fun `비교 문구는 저장 JSON에 칩의 note로 싣고 없으면 싣지 않는다`() {
        val mapper = TestRoasts.mapper

        assertTrue(mapper.writeValueAsString(RoastChip("새벽 출몰률", "41%", "상위 1%급")).contains("\"note\":\"상위 1%급\""))
        assertTrue(!mapper.writeValueAsString(RoastChip("새벽 출몰률", "41%")).contains("note"))
        assertNull(mapper.readValue("""{"label":"새벽 출몰률","value":"41%"}""", RoastChip::class.java).note)
    }

    @Test
    fun `기록 카드의 적은 쪽은 하위 비율 대신 드문 정도로만 말하고 흔하면 말하지 않는다`() {
        assertEquals("100명 중 5명꼴", ChipNote.ofRarity(4.2))
        assertEquals("100명 중 5명꼴", ChipNote.ofRarity(0.0))
        assertEquals("100명 중 13명꼴", ChipNote.ofRarity(12.1))
        assertEquals("100명 중 25명꼴", ChipNote.ofRarity(25.0))
        assertNull(ChipNote.ofRarity(25.1))
        assertEquals("100명 중 5명꼴", ChipNote.ofStat(4.2, 0.1))
        assertNull(ChipNote.ofStat(40.0, 0.8))
    }

    @Test
    fun `기록 카드의 많은 쪽은 배수로 말할 수 없는 밋밋한 중간이면 비교를 비운다`() {
        assertNull(ChipNote.ofStat(57.0, 1.2))
        assertEquals("남들의 1.6배", ChipNote.ofStat(60.0, 1.6))
        assertEquals("상위 30%급", ChipNote.ofStat(70.0, null))
        assertEquals("상위 20%급", ChipNote.ofStat(80.0, 1.2))
    }

    @Test
    fun `기록 카드는 배수로 말할 수 있으면 늘 배수로 말하고 끝값에서 잘린 백분위는 5퍼센트급보다 세게 말하지 않는다`() {
        assertEquals("남들의 3배", ChipNote.ofStat(96.0, 3.0))
        assertEquals("남들의 12배", ChipNote.ofStat(100.0, 12.2))
        assertEquals("상위 5%급", ChipNote.ofStat(100.0, null))
        assertEquals("상위 5%급", ChipNote.ofStat(99.2, 1.1))
        assertEquals("남들의 10배 이상", ChipNote.ofAtLeast(10))
    }

    @Test
    fun `내 평소와 견준 배수는 1점5배 이상일 때만 말한다`() {
        assertEquals("내 평소의 9.2배", ChipNote.ofOwnMultiple(9.2))
        assertEquals("내 평소의 12배", ChipNote.ofOwnMultiple(12.4))
        assertNull(ChipNote.ofOwnMultiple(1.4))
        assertNull(ChipNote.ofOwnMultiple(null))
    }

    @Test
    fun `둘이 나눈 대화에서는 남들의 대신 보통 사람의라고 써서 상대와 견준 것으로 읽히지 않게 한다`() {
        assertEquals("보통 사람의 4.9배", ChipNote.forChat("남들의 4.9배", false))
        assertEquals("남들의 4.9배", ChipNote.forChat("남들의 4.9배", true))
        assertEquals("남들의 4.9배", ChipNote.forChat("남들의 4.9배", null))
        assertEquals("상위 4%급", ChipNote.forChat("상위 4%급", false))
    }

    private fun topPhraseOf(stats: DossierStats): String? =
        (stats.words.phrasesDistinct.toList() + stats.words.phrasesFrequent.toList()).maxByOrNull(PhraseTally::count)?.key

    companion object {
        private const val MESSAGES = 150
        private val LINES = listOf("내일 저녁 ㄱ?", "ㅋㅋㅋㅋㅋㅋㅋ 이거 웃기다", "언제 볼까?", "ㄱㄱ 바로 출발", "새벽인데 안 자?")
    }
}
