package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRoasts
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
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
        assertEquals("보통 사람의 2.4배", ChipNote.ofPercentile(80.0, 2.4))
        assertEquals("보통 사람의 12배", ChipNote.ofPercentile(80.0, 12.3))
        assertEquals("상위 25%급", ChipNote.ofPercentile(75.0, 1.2))
        assertEquals("상위 30%급", ChipNote.ofPercentile(70.0, null))
        assertEquals("하위 5%급", ChipNote.ofPercentile(4.2, 0.1))
        assertEquals("하위 30%급", ChipNote.ofPercentile(30.0, 0.8))
        listOf(92.3, 50.0, 4.2, 20.0).forEach { percentile -> assertTrue("전국" !in ChipNote.ofPercentile(percentile, 0.3)) }
    }

    @Test
    fun `N분의 1은 내림하고 스무분의 일보다 작으면 비율로 말한다`() {
        assertEquals("보통 사람의 3분의 1", ChipNote.ofPercentile(20.0, 0.33))
        assertEquals("보통 사람의 2분의 1", ChipNote.ofPercentile(20.0, 0.45))
        assertEquals("보통 사람의 20분의 1", ChipNote.ofPercentile(20.0, 0.05))
        assertEquals("하위 20%급", ChipNote.ofPercentile(20.0, 0.04))
    }

    @Test
    fun `입버릇은 본인이 가장 많이 친 말이면 내 최다 입버릇으로, 아니면 보통 사람 배수나 말풍선 몇 개 중 하나꼴로 말한다`() {
        assertEquals("내 최다 입버릇", ChipNote.ofPhrase(true, 10, 100, 1.0))
        assertEquals("보통 사람의 5배", ChipNote.ofPhrase(false, 10, 100, 2.0))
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
        assertEquals("보통 사람의 1.6배", ChipNote.ofStat(60.0, 1.6))
        assertEquals("상위 30%급", ChipNote.ofStat(70.0, null))
        assertEquals("상위 20%급", ChipNote.ofStat(80.0, 1.2))
    }

    @Test
    fun `기록 카드는 배수로 말할 수 있으면 늘 배수로 말하고 끝값에서 잘린 백분위는 5퍼센트급보다 세게 말하지 않는다`() {
        assertEquals("보통 사람의 3배", ChipNote.ofStat(96.0, 3.0))
        assertEquals("보통 사람의 12배", ChipNote.ofStat(100.0, 12.2))
        assertEquals("상위 5%급", ChipNote.ofStat(100.0, null))
        assertEquals("상위 5%급", ChipNote.ofStat(99.2, 1.1))
        assertEquals("보통 사람의 10배 이상", ChipNote.ofAtLeast(10))
    }

    @Test
    fun `내 평소와 견준 배수는 1점5배 이상일 때만 말한다`() {
        assertEquals("내 평소의 9.2배", ChipNote.ofOwnMultiple(9.2))
        assertEquals("내 평소의 12배", ChipNote.ofOwnMultiple(12.4))
        assertNull(ChipNote.ofOwnMultiple(1.4))
        assertNull(ChipNote.ofOwnMultiple(null))
    }

    @Test
    fun `기준 분포와 견준 배수는 같은 방으로 읽히지 않게 보통 사람의라고 쓴다`() {
        assertEquals("보통 사람의 4.9배", ChipNote.ofStat(80.0, 4.9))
        assertTrue(listOf(ChipNote.ofPercentile(80.0, 2.4), ChipNote.ofStat(90.0, 3.0), ChipNote.ofAtLeast(10)).none { note -> "남들의" in note.orEmpty() })
    }

    @Test
    fun `15차 - 입버릇 비교는 본인 횟수를 남들 한 사람 평균 횟수와 견주고 남들이 0번일 때만 나만 쓴 말이라 한다`() {
        val group = room(members = 5, othersText = 1_000, phrases = mapOf("ppalri" to 3, "gaeut" to 0, "jinjja" to 400, "geunde" to 60))
        assertEquals("방 평균의 10배 이상", ChipNote.ofPhraseIn(group, "ppalri", 41, 592, 1.0), "남들 넷이 3번이면 한 사람 평균 0.75번, 41번은 55배라 묶는다")
        assertEquals("방 평균의 6.7배", ChipNote.ofPhraseIn(group, "geunde", 100, 592, 4.5), "남들 넷이 60번이면 한 사람 평균 15번")
        assertEquals("이 방에선 나만 씀", ChipNote.ofPhraseIn(group, "gaeut", 9, 592, 0.2))
        assertEquals("말풍선 6개 중 1개꼴", ChipNote.ofPhraseIn(group, "jinjja", 100, 592, 5.0), "방 평균의 1.5배에 못 미치면 본인 값만 쓴다")
        val pair = room(members = 2, othersText = 1_000, phrases = mapOf("bogosip" to 0, "gomawo" to 10))
        assertEquals("상대는 0번", ChipNote.ofPhraseIn(pair, "bogosip", 23, 569, 0.3))
        assertEquals("상대의 4.4배", ChipNote.ofPhraseIn(pair, "gomawo", 44, 569, 1.5), "상대 한 사람의 10번과 견준다")
    }

    @Test
    fun `15차 리뷰 - 반올림하면 10이 되는 9점95배부터 10배 이상으로 묶어 10점0배를 찍지 않는다`() {
        val room = room(members = 2, othersText = 1_000, phrases = mapOf("gogo" to 20))
        assertEquals("상대의 10배 이상", ChipNote.ofPhraseIn(room, "gogo", 199, 500, 1.0), "199 ÷ 20 = 9.95배")
        assertEquals("상대의 9.9배", ChipNote.ofPhraseIn(room, "gogo", 198, 500, 1.0), "198 ÷ 20 = 9.9배")
        assertEquals("보통 사람의 10배 이상", ChipNote.ofPhrase(false, 199, 1_000, 2.0), "19.9 ÷ 2 = 9.95배")
    }

    @Test
    fun `15차 - 판정관이 다시 센 방 평균 배수와 같다`() {
        assertEquals("방 평균의 6.7배", ChipNote.ofPhraseIn(room(members = 5, othersText = 400, phrases = mapOf("gomawo" to 33)), "gomawo", 55, 487, 1.5), "organizer: 남들 4명 33번")
        assertEquals("방 평균의 7.4배", ChipNote.ofPhraseIn(room(members = 5, othersText = 300, phrases = mapOf("wae" to 7)), "wae", 13, 303, 1.0), "coalish: 남들 4명 7번")
        assertEquals("방 평균의 8.6배", ChipNote.ofPhraseIn(room(members = 4, othersText = 600, phrases = mapOf("gogo" to 8)), "gogo", 23, 592, 1.0), "pusher: 남들 3명 8번")
    }

    @Test
    fun `13차 - 남들 글 메시지가 100개보다 적거나 방 집계가 없으면 보통 사람과 견주고 10배가 넘으면 묶는다`() {
        assertEquals("보통 사람의 6.9배", ChipNote.ofPhraseIn(null, "ppalri", 41, 592, 1.0), "41/592 = 100개당 6.9번, 기준 1번의 6.9배다(백분율이 아니다)")
        assertEquals("보통 사람의 6.9배", ChipNote.ofPhraseIn(room(members = 3, othersText = 99, phrases = mapOf("ppalri" to 0)), "ppalri", 41, 592, 1.0))
        assertEquals("보통 사람의 10배 이상", ChipNote.ofPhraseIn(null, "nodap", 27, 543, 0.1))
        assertEquals("보통 사람의 10배 이상", ChipNote.ofPhrase(false, 27, 543, 0.1))
        assertEquals("보통 사람의 10배 이상", ChipNote.ofPhraseIn(room(members = 3, othersText = 1_000), "nodap", 27, 543, 0.1), "목록 밖 입버릇은 보통 사람과 견준다")
    }

    @Test
    fun `13차 - 시간대 비율은 개수로 견주고 남들 칸이 0개일 때만 나뿐이라 하며 1점5배에 못 미치면 말하지 않는다`() {
        val night = withRoom(selfNight = 83, room(members = 5, othersNight = 40))
        assertTrue(ChipNote.hasRoomRatio(night, "night_ratio"))
        assertEquals("방 평균의 2.1배", ChipNote.ofRoomRatio(night, "night_ratio"), "13차 nightowl: 남들 40%라 '남들의 14배'가 아니라 2.1배다")
        assertNull(ChipNote.ofRoomRatio(withRoom(selfNight = 33, room(members = 5, othersNight = 26)), "night_ratio"))
        assertEquals("이 방에선 나뿐", ChipNote.ofRoomRatio(withRoom(selfNight = 20, room(members = 4, othersNight = 0)), "night_ratio"))
        assertEquals("상대는 0번", ChipNote.ofRoomRatio(withRoom(selfNight = 20, room(members = 2, othersNight = 0)), "night_ratio"))
        assertEquals("방 평균의 100배", ChipNote.ofRoomRatio(withRoom(selfNight = 20, room(members = 4, othersNight = 1, othersTotal = 500)), "night_ratio"), "비율이 0.002라도 1개면 0으로 보지 않는다")
        assertNull(ChipNote.ofRoomRatio(withRoom(selfNight = 0, room(members = 4, othersNight = 0)), "night_ratio"))
        assertTrue(!ChipNote.hasRoomRatio(night, "laugh_density"))
        assertTrue(!ChipNote.hasRoomRatio(withRoom(selfNight = 83, room(members = 5, othersNight = 40, othersTotal = 99)), "night_ratio"), "남들 말풍선이 100개보다 적다")
        assertTrue(!ChipNote.hasRoomRatio(base, "night_ratio"))
    }

    private val base: DossierStats by lazy { TestDossiers.tally(TestDossiers.selves(listOf("안녕")), dossier).stats }

    /** 본인 말풍선 100개 가운데 [selfNight]개를 새벽에 보낸 집계에 방 집계 [room]을 붙인다. */
    private fun withRoom(selfNight: Int, room: RoomStats): DossierStats {
        val hourly = List(24) { hour -> if (hour == 0) selfNight else if (hour == 12) 100 - selfNight else 0 }
        return base.copy(clock = base.clock.copy(hourly = hourly, weekday = List(7) { day -> if (day == 0) 100 else 0 }), room = room)
    }

    private fun room(members: Int, othersText: Int = 1_000, phrases: Map<String, Int> = emptyMap(), othersNight: Int = 0, othersTotal: Int = 100): RoomStats =
        RoomStats(othersTotal + 100, members, 1, othersText, RoomBuckets(othersTotal, othersNight, 0, 0, 0), phrases)

    private fun topPhraseOf(stats: DossierStats): String? =
        (stats.words.phrasesDistinct.toList() + stats.words.phrasesFrequent.toList()).maxByOrNull(PhraseTally::count)?.key

    companion object {
        private const val MESSAGES = 150
        private val LINES = listOf("내일 저녁 ㄱ?", "ㅋㅋㅋㅋㅋㅋㅋ 이거 웃기다", "언제 볼까?", "ㄱㄱ 바로 출발", "새벽인데 안 자?")
    }
}
