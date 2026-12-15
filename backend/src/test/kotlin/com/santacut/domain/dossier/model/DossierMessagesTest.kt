package com.santacut.domain.dossier.model

import com.santacut.TestDossiers
import com.santacut.TestDossiers.partner
import com.santacut.TestDossiers.self
import com.santacut.TestDossiers.selves
import com.santacut.TestDossiers.tally
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 조서 집계값을 항목마다 확인한다. 본인 메시지만 세고, 상대 메시지는 답장 간격과 묶음 경계에만 쓰는지도 본다. */
class DossierMessagesTest {
    @Test
    fun `메시지 수, 글 메시지 수, 글자 수, 가장 바쁜 날, 최장 연속 일수는 본인 메시지로 하루 경계 05시로, 활동일은 달력 날짜로 센다`() {
        val messages = listOf(
            self(at(3, 2, 10), "안녕"), self(at(3, 3, 4), "새벽"), self(at(3, 3, 10), "ㅎ"),
            partner(at(3, 3, 11), "상대가 아주 길게 보낸 말"),
        )

        val volume = tally(messages).stats.volume

        assertEquals(VolumeStats(3, 3, 5, 2, BusiestDay(2, 3, 2), 2, 0), volume)
    }

    @Test
    fun `ㅋ·ㅎ와 ㅠ·ㅜ 글자 수, 100개당 밀도, 최장 ㅋ 연타와 그 달·시를 센다`() {
        val messages = listOf(self(at(3, 2, 10), "ㅋㅋㅋ"), self(at(8, 10, 23), "ㅋㅋㅋㅋㅋ ㅎㅎ"), self(at(9, 1, 12), "ㅠㅠ"))

        val laugh = tally(messages).stats.laugh

        assertEquals(LaughStats(10, 333.3, LaughRun(5, 8, 23), 2, 66.7), laugh)
    }

    @Test
    fun `이모지는 피부색이 붙어도 하나로 세고 많이 쓴 순서로 셋까지 남긴다`() {
        val messages = selves(listOf("👍🏻👍🏻", "😂", "😂😂 하하"))

        val emoji = tally(messages).stats.emoji

        assertEquals(listOf(EmojiTally("😂", 3), EmojiTally("👍🏻", 2)), emoji.top.toList())
        assertEquals(166.7, emoji.density)
    }

    @Test
    fun `시간대·달·요일 분포와 심야 비율, 가장 붐빈 달과 조용한 달의 배수를 센다`() {
        val messages = List(3) { index -> self(at(1, 10, 1).plusMinutes(index.toLong()), "새벽 $index") } + self(at(2, 10, 12), "낮")

        val clock = tally(messages).stats.clock

        assertEquals(3, clock.hourly[1])
        assertEquals(listOf(3, 1), clock.monthly.take(2))
        assertEquals(3, clock.weekday[FRIDAY])
        assertEquals(1, clock.peakHour)
        assertEquals(0.75, clock.nightRatio)
        assertEquals(Triple(1, 2, 3.0), Triple(clock.busiestMonth, clock.quietestMonth, clock.monthRatio))
    }

    @Test
    fun `1대1 대화에서 상대 말 바로 뒤에 온 본인 답장 간격의 중앙값을 분으로 낸다`() {
        val reply = tally(conversation(samples = 10)).stats.reply

        assertEquals(ReplyStats(true, SLOW_REPLY_MINUTES.toInt()), reply)
    }

    @Test
    fun `표본이 10개보다 적거나 단체방이면 답장 간격은 없다`() {
        assertNull(tally(conversation(samples = 8)).stats.reply.medianMinutes)
        val group = conversation(samples = 10) + partner(at(12, 1, 10), "다른 사람", "상대2")
        assertFalse(tally(group).stats.reply.oneOnOne)
        assertNull(tally(group).stats.reply.medianMinutes)
    }

    @Test
    fun `밤을 넘긴 간격은 답장으로 보지 않아 몇 분 안에 답하는 대화의 답장 간격이 몇 분으로 나온다`() {
        val quick = List(12) { index ->
            val asked = at(5, 1 + index, 21)
            listOf(partner(asked, "물어봄"), self(asked.plusMinutes(2), "답함"), partner(asked.plusMinutes(3), "자자"))
        }.flatten()
        val overnight = List(12) { index -> self(at(5, 2 + index, 9), "잘 잤어") }

        val reply = tally((quick + overnight).sortedBy(ScoringMessage::localTime)).stats.reply

        assertEquals(2, reply.medianMinutes)
    }

    @Test
    fun `메시지 모양과 3분 안의 본인 연속 묶음을 센다`() {
        val start = at(3, 2, 10)
        val messages = listOf(
            self(start, "가"), self(start.plusMinutes(1), "가나다라마바"), partner(start.plusMinutes(2), "응"),
            self(start.plusMinutes(3), "뭐?"), self(start.plusMinutes(10), "와!"),
        )

        val style = tally(messages).stats.style

        assertEquals(MessageStyle(2.8, 0.75, 1.3, 2, 0.25, 0.25, 6, 1), style)
    }

    @Test
    fun `물음표 비율은 반각·전각 물음표가 든 말풍선 수를 사진까지 포함한 본인 말풍선 전부로 나눈다`() {
        val messages = selves(listOf("밥 ㄱ?", "언제 와？", "몰라??", "응", "사진", "이모티콘"))

        val style = tally(messages).stats.style

        assertEquals(3, style.questionCount)
        assertEquals(0.5, style.questionRatio)
    }

    @Test
    fun `입버릇은 말풍선 안에 나온 자리를 모두 세고 ㅇㅋㅇㅋ는 ㅇㅋ 2번과 ㅇㅋㅇㅋ 1번으로 센다`() {
        val real = TestDossiers.readReal()
        val messages = selves(listOf("4월첫재쭈 ㄱㄱㅍ", "ㄱㄱ?", "롤ㄱ?", "ㅇㅋㅇㅋ", "ㅇㅋ", "ㄱㄱ ㄱㄱ"))

        val counted = assertNotNull(tally(messages, real).stats.words.phrasesCounted).toList().associate { tally -> tally.key to tally.count }

        assertEquals(4, counted["gogo"])
        assertEquals(2, counted["giyeok_q"])
        assertEquals(3, counted["ok"])
        assertEquals(1, counted["okok"])
    }

    @Test
    fun `물음표 말풍선은 남긴 본문 뒤로 잘린 물음표도 세고 본문이 빈 말풍선은 분모에만 든다`() {
        val start = at(3, 2, 10)
        val messages = listOf(
            ScoringMessage(start, "가".repeat(LONG_TEXT), hiddenQuestion = true), self(start.plusMinutes(10), "갈래?"),
            self(start.plusMinutes(20), ""), self(start.plusMinutes(30), "응"),
        )

        val style = tally(messages).stats.style

        assertEquals(2, style.questionCount)
        assertEquals(0.5, style.questionRatio)
    }

    @Test
    fun `입버릇마다 실제로 친 꼴을 처음 쓴 때를 담는다`() {
        val real = TestDossiers.readReal()
        val messages = listOf(
            self(LocalDateTime.of(2026, 1, 16, 21, 13), "방탈출 ㅇㅋ"), self(LocalDateTime.of(2026, 3, 16, 13, 56), "4월첫재쭈 ㄱㄱㅍ"),
            self(LocalDateTime.of(2026, 3, 16, 15, 9), "그럼 금토 ㄱㄱ?"),
        )

        val counted = assertNotNull(tally(messages, real).stats.words.phrasesCounted).toList().associateBy(PhraseTally::key)

        assertEquals(LocalDateTime.of(2026, 3, 16, 13, 56), counted.getValue("gogo").firstAt)
        assertEquals(LocalDateTime.of(2026, 1, 16, 21, 13), counted.getValue("ok").firstAt)
    }

    @Test
    fun `입버릇은 허용 어휘만 많이 쓴 순서와 특이도 순서로 고르고 한 글자 말은 낱말일 때만 센다`() {
        val messages = selves(List(10) { "진짜 ㅇㅋ" } + List(5) { "헐 그래" } + listOf("헐랭"))

        val words = tally(messages).stats.words

        assertEquals(listOf("jinjja" to 10, "okay" to 10, "heol" to 5), words.phrasesFrequent.toList().map { it.key to it.count })
        assertEquals(listOf("heol", "okay", "jinjja"), words.phrasesDistinct.toList().map(PhraseTally::key))
    }

    @Test
    fun `따뜻한 말, 막별 주제, 욕설 합산을 센다`() {
        val messages = listOf(
            self(at(3, 2, 10), "고마워 진짜 고맙다"), self(at(3, 3, 10), "밥 먹자 치킨"), self(at(9, 1, 10), "여행 가자 ㅅㅂ"),
        )

        val words = tally(messages).stats.words

        assertEquals(mapOf("thanks" to 2), words.kindWords.toMap())
        assertEquals(mapOf("food" to listOf(2, 0, 0), "travel" to listOf(0, 0, 1)), words.topics.toMap())
        assertEquals(1, words.bleepCount)
    }

    @Test
    fun `위기 표현이 1000개당 기준 이상이면 담백 톤이고 그 횟수는 집계에 남기지 않는다`() {
        val heavy = tally(selves(listOf("우울해", "그래")))
        val normal = tally(selves(listOf("좋아", "그래")))

        assertEquals(DossierTone.MILD, heavy.tone)
        assertEquals(DossierTone.NORMAL, normal.tone)
        assertFalse(TestDossiers.mapper.writeValueAsString(heavy.stats).contains("우울"))
    }

    @Test
    fun `저장용 JSON에는 원문이 들어가지 않고 다시 읽으면 같은 집계다`() {
        val messages = selves(listOf("진짜 비밀 이야기 http://example.com 010-1234-5678", "ㅋㅋ 진짜", "진짜 고마워"))
        val stats = tally(messages).stats

        val json = TestDossiers.mapper.writeValueAsString(stats)

        assertTrue(listOf("비밀", "example", "010-").none(json::contains), json)
        assertEquals(json, TestDossiers.mapper.writeValueAsString(TestDossiers.mapper.readValue(json, DossierStats::class.java)))
    }

    @Test
    fun `사진 같은 자리표시는 메시지 수와 활동일에는 세고 글자 수와 밀도·비율의 분모에서는 뺀다`() {
        val messages = selves(listOf("사진", "사진 3장", "ㅋㅋ", "😂ab"))

        val stats = tally(messages).stats

        assertEquals(4, stats.volume.messageCount)
        assertEquals(2, stats.volume.textCount)
        assertEquals(5, stats.volume.charCount)
        assertEquals(100.0, stats.laugh.laughDensity)
        assertEquals(1.0, stats.style.shortRatio)
    }

    @Test
    fun `글자 수와 길이는 코드 포인트로 세어 이모지 하나를 한 글자로 본다`() {
        val stats = tally(selves(listOf("😂😂😂"))).stats

        assertEquals(3, stats.volume.charCount)
        assertEquals(3, stats.style.longestMessageLength)
    }

    @Test
    fun `1월 1일 새벽 메시지는 지난해 12월이 아니라 1월과 1막으로 센다`() {
        val messages = listOf(self(LocalDateTime.of(2026, 1, 1, 3, 0), "밥 먹자"), self(LocalDateTime.of(2026, 1, 1, 4, 0), "밥"))

        val stats = tally(messages).stats

        assertEquals(2, stats.clock.monthly[0])
        assertEquals(0, stats.clock.monthly[DECEMBER])
        assertEquals(1, stats.clock.busiestMonth)
        assertEquals(BusiestDay(2, 1, 1), stats.volume.busiestDay)
        assertEquals(mapOf("food" to listOf(2, 0, 0)), stats.words.topics.toMap())
    }

    @Test
    fun `이슈 260 - 출석일은 달력 날짜로 세어 1월 2일 새벽 메시지도 1월 2일 하루로 센다`() {
        val stats = tally(listOf(self(LocalDateTime.of(2026, 1, 2, 3, 0), "새벽"), self(LocalDateTime.of(2026, 1, 1, 12, 0), "낮"))).stats

        assertEquals(2, stats.volume.activeDays, "기준 셈처럼 자정 경계로 센다(하루 경계 05시로 세면 53일, 실제 54일)")
        assertEquals(BusiestDay(2, 1, 1), stats.volume.busiestDay, "최다일은 그대로 하루 경계 05시로 센다")
    }

    @Test
    fun `이슈 260 - 사진·이모티콘은 사진 장 수와 이모티콘만 세고 동영상·파일·삭제 안내는 넣지 않는다`() {
        val stats = tally(selves(listOf("사진", "사진 3장", "이모티콘", "동영상", "파일: a.pdf", "삭제된 메시지입니다.", "안녕"))).stats

        assertEquals(5, stats.volume.mediaCount)
    }

    @Test
    fun `이슈 260 - 최장 메시지 길이는 링크 주소를 빼고 직접 친 글자로 잰다`() {
        val stats = tally(selves(listOf("여기 https://map.example.com/place/1234567890?query=abcdefghijklmnop 어때", "짧게 친 말"))).stats

        assertEquals(6, stats.style.longestMessageLength, "'여기  어때'의 앞뒤 공백만 뗀 글자 수다")
    }

    @Test
    fun `인스타그램 DM은 1대1이어도 답장 간격을 재지 않는다`() {
        val reply = tally(conversation(samples = 10), source = DataSource.INSTAGRAM).stats.reply

        assertTrue(reply.oneOnOne)
        assertNull(reply.medianMinutes)
    }

    @Test
    fun `한 글자 입버릇은 뒤에 ㅋ·ㅎ·ㅠ·ㅜ가 붙어도 센다`() {
        val words = tally(selves(List(5) { "헐ㅋㅋ" } + List(3) { "ㅋㅋ헐ㅠㅠ" } + listOf("헐랭"))).stats.words

        assertEquals(listOf("heol" to 8), words.phrasesFrequent.toList().map { it.key to it.count })
    }

    @Test
    fun `13차 - 입버릇은 묶음 횟수와 함께 본인이 가장 많이 친 표면형과 그 횟수를 남긴다`() {
        val words = tally(selves(List(5) { "고마워" } + List(2) { "땡큐" } + List(3) { "아님" }), TestDossiers.readReal()).stats.words
        val byKey = words.phrasesFrequent.toList().associateBy(PhraseTally::key)

        assertEquals(PhraseTally("gomawo", "고마워", "polite", 7, "고마워", 5, LocalDateTime.of(2026, 3, 2, 10, 0)), byKey["gomawo"])
        assertEquals("아님" to 3, byKey.getValue("anya").let { tally -> tally.shownPhrase() to tally.shownCount() }, "한 번도 안 친 '아냐'로 찍지 않는다")
    }

    @Test
    fun `13차 - 방 집계는 사람 수, 말풍선 순위, 남들의 시각 분포와 본인 입버릇의 남들 횟수만 센다`() {
        val messages = List(3) { index -> partner(at(3, 2, 1).plusMinutes(index.toLong()), "빨리 와", "상대1") } +
            partner(at(3, 2, 12), "진짜?", "상대2") + List(2) { index -> self(at(3, 2, 13).plusMinutes(index.toLong()), "빨리 빨리") }

        val room = requireNotNull(tally(messages, TestDossiers.readReal()).stats.room)

        assertEquals(Triple(6, 3, 2), Triple(room.messageCount, room.memberCount, room.selfRank))
        assertEquals(mapOf("ppalri" to 3), room.othersPhrases, "본인 입버릇 목록 밖 말('진짜')은 남기지 않는다")
        assertEquals(RoomBuckets(total = 4, night = 3, morning = 0, officeHours = 1, weekend = 3), room.othersBuckets, "시간대 칸 네 개만 남긴다(월요일 새벽 1시는 하루 경계로 일요일)")
        assertEquals(4, room.othersTextCount)
        assertEquals(2.0 / 6, room.shareOf(2))
        assertEquals(1.0, room.averageMultipleOf(2), "방 평균은 남들 한 사람 평균(4÷2)이다")
        assertEquals(0, room.activeOthers, "말풍선 10개 이상 보낸 남들이 없으면 0명이고 평균은 남들 사람 수로 낸다")
    }

    @Test
    fun `13차 - 방 집계는 JSON으로 저장했다 읽어도 같고 계산 값(isPair)이나 남의 원문은 저장하지 않는다`() {
        val messages = List(3) { index -> partner(at(3, 2, 1).plusMinutes(index.toLong()), "빨리 와 비밀이야", "상대1") } +
            List(2) { index -> self(at(3, 2, 13).plusMinutes(index.toLong()), "빨리 빨리") }
        val stats = tally(messages, TestDossiers.readReal()).stats

        val json = TestDossiers.mapper.writeValueAsString(stats)

        val read = TestDossiers.mapper.readValue(json, DossierStats::class.java)
        assertEquals(stats.room, read.room)
        assertEquals(json, TestDossiers.mapper.writeValueAsString(read))
        val withoutJudgment = TestDossiers.mapper.writeValueAsString(stats.copy(judgment = null))
        assertFalse("\"pair\"" in withoutJudgment || "비밀" in withoutJudgment || "상대1" in withoutJudgment, withoutJudgment)
        assertTrue(requireNotNull(stats.room).isPair())
    }

    @Test
    fun `표본 이벤트로 다시 센 집계는 방 집계를 빼고 쓴다`() {
        val messages = listOf(partner(at(3, 2, 1), "와", "상대1"), self(at(3, 2, 13), "응"))

        assertNull(tally(messages).withoutRoom().stats.room)
    }

    @Test
    fun `단골 요일은 두 번째 요일의 1점3배 이상일 때만이다`() {
        val clock = tally(selves(listOf("안녕"))).stats.clock

        assertEquals("월", clock.copy(weekday = listOf(13, 10, 0, 0, 0, 0, 0)).topWeekday())
        assertNull(clock.copy(weekday = listOf(12, 10, 0, 0, 0, 0, 0)).topWeekday(), "1.2배는 단골 요일이 아니다(캐릭터 특징과 기록 카드가 같은 규칙)")
        assertNull(clock.copy(weekday = listOf(13, 10)).topWeekday())
    }

    @Test
    fun `다른 사람이 한 번도 말하지 않은 대화는 견줄 방이 없어 방 집계가 null이다`() {
        assertNull(tally(selves(listOf("안녕", "응"))).stats.room)
    }

    @Test
    fun `상대 메시지 본문은 입버릇, 주제, 따뜻한 말, 욕설, 위기 표현에 세지 않는다`() {
        val partnerTexts = "진짜 헐 밥 여행 고마워 미안 ㅅㅂ 우울해"
        val messages = List(30) { index -> partner(at(3, 2, 10).plusMinutes(index * 2L), partnerTexts) } + self(at(3, 3, 10), "응")

        val tally = tally(messages)

        assertTrue(tally.stats.words.phrasesFrequent.isEmpty())
        assertEquals(emptyMap(), tally.stats.words.topics.toMap())
        assertEquals(emptyMap(), tally.stats.words.kindWords.toMap())
        assertEquals(0, tally.stats.words.bleepCount)
        assertEquals(DossierTone.NORMAL, tally.tone)
    }

    @Test
    fun `위기 표현은 300자 넘게 긴 메시지의 뒷부분에 있어도 센다`() {
        val long = "가".repeat(LONG_PREFIX) + " 우울해"

        assertEquals(DossierTone.MILD, tally(selves(listOf(long, "그래"))).tone)
    }

    @Test
    fun `이모지는 결합(ZWJ) 묶음을 하나로 세고 결합 문자를 덧붙인 긴 묶음은 세지 않는다`() {
        val family = "👨‍👩‍👧"
        val noisy = "😂" + "‍".repeat(Graphemes.MAX_EMOJI_LENGTH)

        val emoji = tally(selves(listOf(family + family, noisy))).stats.emoji

        assertEquals(listOf(EmojiTally(family, 2)), emoji.top.toList())
    }

    /** 상대 말 뒤 [SLOW_REPLY_MINUTES]분 만에 본인이 답한 표본 [samples]개와, 5분 만에 답한 표본 하나. */
    private fun conversation(samples: Int): List<ScoringMessage> =
        List(samples) { index ->
            val asked = at(4, 1, 9).plusHours(index * 2L)
            listOf(partner(asked, "물어봄"), self(asked.plusMinutes(SLOW_REPLY_MINUTES), "답함"))
        }.flatten() + listOf(partner(at(11, 1, 9), "또 물어봄"), self(at(11, 1, 9).plusMinutes(5), "빨리 답함"))

    private fun at(month: Int, day: Int, hour: Int): LocalDateTime = LocalDateTime.of(2026, month, day, hour, 0)

    companion object {
        private const val FRIDAY = 4
        private const val DECEMBER = 11
        private const val LONG_PREFIX = 400
        private const val SLOW_REPLY_MINUTES = 20L
        private const val LONG_TEXT = 2000
    }
}
