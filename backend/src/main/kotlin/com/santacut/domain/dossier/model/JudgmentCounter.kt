package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.ScoringMessage
import java.time.Duration

/**
 * 심판 덱의 방 안 비교 재료([JudgmentStats])를 쌓는다. 시각순 메시지를 한 번만 훑으며 사람마다 개수와 답장 간격만 더하고,
 * 본인과 상대 사이의 차례 바뀜을 세고, 올해의 장면은 하루치 말풍선만 잠깐 들고 있다가 가장 많은 날의 몇 줄만 남긴다([SceneFinder]).
 */
class JudgmentCounter {
    private val speakers = LinkedHashMap<String, SpeakerCounts>()
    private val exchanges = HashMap<String, Int>()
    private val partnerGaps = HashMap<String, ReplyGaps>()
    private val scenes = SceneFinder()
    private var previous: ScoringMessage? = null

    fun add(message: ScoringMessage) {
        val before = previous
        val gap = before?.let { found -> Duration.between(found.localTime, message.localTime).toMinutes() }
        speakers.getOrPut(message.speaker) { SpeakerCounts() }.add(message, gap == null || gap > STARTER_GAP_MINUTES, gap.takeIf { before?.speaker != message.speaker })
        if (before != null && gap != null) addExchange(before, message, gap)
        scenes.add(message)
        previous = message
    }

    /** 쌓은 재료. 본인 말이 없거나 다른 사람이 한 번도 말하지 않았으면(견줄 방이 없다) null이다. */
    fun stats(): JudgmentStats? {
        if (ScoringMessage.SELF !in speakers || speakers.size < MIN_SPEAKERS) return null
        val tallies = speakers.map { (speaker, counts) -> counts.toTally(labelOf(speaker)) }
            .sortedWith(compareByDescending(SpeakerTally::messageCount).thenBy(SpeakerTally::speaker))
        val partner = exchanges.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { entry -> entry.value }.thenBy { entry -> labelOf(entry.key) }).firstOrNull()
            ?.let { (speaker, count) -> PartnerTally(labelOf(speaker), count, partnerGaps[speaker]?.medianMinutes()) }
        return JudgmentStats(tallies, partner, scenes.scene(::labelOf))
    }

    private fun addExchange(before: ScoringMessage, message: ScoringMessage, gap: Long) {
        val partner = when {
            before.speaker == message.speaker -> return
            message.isSelf() -> before.speaker
            before.isSelf() -> message.speaker
            else -> return
        }
        exchanges.merge(partner, 1, Int::plus)
        if (message.isSelf() && gap in 0..REPLY_WINDOW_MINUTES) partnerGaps.getOrPut(partner, ::ReplyGaps).add(gap)
    }

    /** 한 사람의 개수와 답장 간격. */
    private class SpeakerCounts {
        private var messages = 0
        private var starters = 0
        private var nights = 0
        private var questions = 0
        private val gaps = ReplyGaps()

        fun add(message: ScoringMessage, starter: Boolean, replyGap: Long?) {
            messages++
            if (starter) starters++
            if (message.localTime.hour < NIGHT_END_HOUR) nights++
            if (message.asksQuestion()) questions++
            if (replyGap != null && replyGap in 0..REPLY_WINDOW_MINUTES) gaps.add(replyGap)
        }

        fun toTally(speaker: String): SpeakerTally = SpeakerTally(speaker, messages, starters, nights, questions, gaps.medianMinutes())
    }

    companion object {
        /** 방이 이만큼(분) 넘게 조용하다가 온 말풍선을 대화를 연 말풍선으로 센다. */
        const val STARTER_GAP_MINUTES = 120L

        /** 답장으로 보는 간격 상한(분). 조서 답장 간격([ReplyCounter])과 같은 3시간이다. */
        const val REPLY_WINDOW_MINUTES = 180L

        /** 올빼미로 세는 시각의 끝(이 시 전). 조서 새벽 비율과 같은 0~5시다. */
        const val NIGHT_END_HOUR = 5
        private const val MIN_SPEAKERS = 2
        private const val PARTNER = "상대"
        private const val FIRST_PARTNER = "상대1"

        /** 응답에 싣는 화자 표시. 본인은 [SpeakerTally.SELF], 상대가 한 명이라 번호 없이 `상대`인 표시는 `상대1`로 맞춘다. */
        fun labelOf(speaker: String): String = when (speaker) {
            ScoringMessage.SELF -> SpeakerTally.SELF
            PARTNER -> FIRST_PARTNER
            else -> speaker
        }
    }
}
