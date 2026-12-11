package com.santacut.domain.roast.model

import java.time.Duration
import java.time.LocalDateTime
import java.time.MonthDay
import kotlin.math.roundToLong

/**
 * 장문 보고서 문장 하나가 그 문장이 가리키는 줄([refs]: 절의 인용 줄과 작가가 댄 line_ids)의 장면 사실([SceneFact])과 맞는지 본다(recap-report 13판).
 * 운영 보고서가 다른 날 두 장면을 한 이야기로 엮고, 다른 사람이 꺼낸 제안을 본인 제안으로, 11분을 '1분 만의 양보'로, 다른 사람 답이 끼어든 두 말을 '연달아'로 썼다(오너 제보).
 * 어긋난 문장은 그 문장만 뺀다([ReportAnswer]). 사유([TIME_GAP], [BURST], [DATE], [PROPOSAL])는 로그 수 세기에만 쓴다.
 *
 * - 시간 간격(`N분 만`, `N시간 뒤`, `한 시간 후`, `몇 분 만`): 가리킨 줄에서 같은 장면 메시지까지의 간격이나 그 줄 앞뒤 창 안 두 메시지 사이 간격 가운데 같은 값이 있어야 한다.
 *   12 이하 수도 따진다.
 * - 연달아 말(연달아, 연속으로, 연타, 잇달아, 몰아서 보냈): 가리킨 줄이 모두 한 연달아 묶음 안이어야 한다. `N연타`처럼 서버가 센 연타 수를 그대로 쓴 문장은 받는다.
 * - 날짜(`N월 N일`, `MM-dd`): 가리킨 줄과 그 창 메시지의 날이거나 서버 사실의 날([ReportGrounds.factDates])이어야 하고, 분석한 메시지가 있는 날이어야 한다
 *   ([ReportGrounds.isTalkDay], 이슈 #217: 메시지 없는 1월 9일을 첫 ㄱㄱ 날로 썼다). 서버 사실에 있는 마지막 대화 뒤 날(선물 도착 예정일)만 예외다.
 * - 제안 말(제안했, 먼저 꺼냈, 하자고 했, 추진했): 그 문장의 낱말이 가리킨 줄 창에서 다른 사람이 먼저 꺼낸 낱말이면 뺀다(다른 사람을 주어로 쓴 문장은 받는다).
 * - 장면 날짜(이슈 #226, [SCENE_DATE]): 가리킨 줄 장면에 날짜 표현([SceneFact.mentionedDates])이 있으면 그 장면의 일정·약속·날짜를 말하는 문장([SCHEDULE_WORD])은
 *   그 날짜를 하나 이상 적어야 한다. 문장이 `N일`로 적은 날은 그 장면 말풍선의 날짜 표현이나 보낸 날, 서버 사실의 날 가운데 있어야 한다. 가리킨 줄에 장면 사실이 없으면 따지지 않는다.
 */
class ReportSceneGuard(private val grounds: ReportGrounds, private val refs: Collection<Int>) {
    private val facts: List<SceneFact> by lazy { refs.distinct().mapNotNull(grounds.sceneOf) }

    /**
     * 쓸 수 있는 간격(분): 가리킨 줄에서 같은 장면 메시지까지의 간격과, 가리킨 줄 앞뒤 창 안 두 메시지 사이 간격. 창 밖 두 메시지 사이 간격은 그 줄을 가리킨 문장의 간격으로 보지 않는다.
     */
    private val gaps: Set<Long> by lazy {
        facts.flatMap { fact ->
            val anchored = fact.sceneTimes.map { time -> minutesBetween(fact.time, time) }
            val window = fact.times().flatMap { first -> fact.times().map { second -> minutesBetween(first, second) } }
            anchored + window
        }.filter { gap -> gap > 0 }.toSet()
    }

    private fun minutesBetween(first: LocalDateTime, second: LocalDateTime): Long = Duration.between(first, second).abs().toMinutes()

    /**
     * [sentence]에서 가리킨 줄 장면의 날짜 표현([SceneFact.mentionedDates], `19일 점심 이후`)을 지운 글(이슈 #232). 다른 사람 말 옮김 검사가 이 글을 본다.
     * 장면 날짜 규칙이 다른 사람이 말한 날짜를 그대로 쓰게 하는데, 그 표현이 여덟 글자를 넘으면 옮김으로 떨어져 일정 장면 문장이 늘 빠졌다.
     */
    fun withoutSceneDates(sentence: String): String =
        facts.flatMap(SceneFact::mentionedDates).map(SceneDate::phrase).distinct().sortedByDescending(String::length)
            .fold(sentence) { written, phrase -> written.replace(phrase, DATE_FILL) }

    /** [sentence]가 어긋난 사유. 맞으면 null이다. */
    fun problemIn(sentence: String): String? = when {
        !gapsHold(sentence) -> TIME_GAP
        !burstHolds(sentence) -> BURST
        !datesHold(sentence) -> DATE
        !sceneDatesHold(sentence) -> SCENE_DATE
        creditsPartnerProposal(sentence) -> PROPOSAL
        else -> null
    }

    private fun gapsHold(sentence: String): Boolean = GAP.findAll(sentence).all { match ->
        val amount = match.groupValues[1]
        val hours = match.groupValues[2] == HOUR
        when {
            amount == SOME && hours -> gaps.any { gap -> gap / MINUTES_PER_HOUR in SOME_RANGE }
            amount == SOME -> gaps.any { gap -> gap in SOME_RANGE }
            hours -> gaps.any { gap -> hoursOf(amount) in setOf(gap / MINUTES_PER_HOUR, (gap.toDouble() / MINUTES_PER_HOUR).roundToLong()) }
            else -> amount.toLongOrNull() in gaps
        }
    }

    private fun hoursOf(amount: String): Long? = NATIVE_NUMBERS[amount] ?: amount.toLongOrNull()

    private fun burstHolds(sentence: String): Boolean {
        if (!BURST_WORD.containsMatchIn(sentence)) return true
        val counted = COUNTED_RUN.findAll(sentence).any { match -> match.groupValues[1] in grounds.numbers }
        val bursts = facts.map(SceneFact::burst)
        return counted || (bursts.isNotEmpty() && bursts.first() != null && bursts.distinct().size == 1 && facts.size == refs.distinct().size)
    }

    private fun datesHold(sentence: String): Boolean {
        val written = ReportGrounds.datesIn(sentence)
        if (written.isEmpty()) return true
        val scenes: Set<MonthDay> = facts.flatMap(SceneFact::dates).toSet()
        return written.all { day ->
            val known = day in scenes || day in grounds.factDates
            known && (grounds.isTalkDay(day) || (day in grounds.factDates && grounds.isAfterTalk(day)))
        }
    }

    private fun sceneDatesHold(sentence: String): Boolean {
        if (facts.isEmpty()) return true
        val mentioned = facts.flatMap(SceneFact::mentionedDates)
        val knownDays = mentioned.mapNotNull(SceneDate::day) + facts.flatMap(SceneFact::dates).map(MonthDay::getDayOfMonth) +
            grounds.factDates.map(MonthDay::getDayOfMonth)
        if (!knownDays.containsAll(SceneDate.daysIn(sentence))) return false
        return mentioned.isEmpty() || !SCHEDULE_WORD.containsMatchIn(sentence) || mentioned.any { date -> date.isWrittenIn(sentence) }
    }

    private fun creditsPartnerProposal(sentence: String): Boolean {
        if (!PROPOSAL_VERB.containsMatchIn(sentence) || PARTNER_SUBJECTS.any(sentence::contains)) return false
        val partnerFirst = refs.distinct().flatMap(grounds.partnerFirstStems).toSet()
        return TextProblems.contentStemsOf(sentence).any { stem -> stem in partnerFirst && stem !in PROPOSAL_STEMS }
    }

    companion object {
        const val TIME_GAP = "time_gap"
        const val BURST = "burst"
        const val DATE = "date"
        const val PROPOSAL = "proposal"
        const val SCENE_DATE = "scene_date"

        /** 옮김 검사 전에 장면 날짜 표현 자리를 채우는 글자(말풍선에 없는 글자라 앞뒤 글이 이어 붙지 않는다). */
        private const val DATE_FILL = "□"

        /** 일정·약속·날짜를 말하는 낱말. 이 말이 든 문장은 장면의 날짜 표현을 하나 이상 적어야 한다(이슈 #226). */
        private val SCHEDULE_WORD = Regex("일정|날짜|약속|언제|며칠|당일|날을 정|날로 정|가능한 날|시간을 맞")

        private const val HOUR = "시간"
        private const val SOME = "몇"
        private const val MINUTES_PER_HOUR = 60L

        /** '몇 분', '몇 시간'으로 쓸 수 있는 값 범위. */
        private val SOME_RANGE = 2L..9L
        private val NATIVE_NUMBERS = mapOf("한" to 1L, "두" to 2L, "세" to 3L, "네" to 4L, "다섯" to 5L)

        /** 시간 간격 표현. 수(숫자, 낱말 머리에 오는 한·두·세·네·다섯·몇. 약속한 시간의 한은 보지 않는다) + 분·시간 + 간격 말(만, 뒤, 후, 도 안, 안에, 사이, 간격, 차이, 컷). '3시간짜리'·'N분 동안' 같은 길이 말은 보지 않는다. */
        private val GAP = Regex("(\\d+|(?<![가-힣])(?:다섯|한|두|세|네|몇))\\s*(분|시간)\\s*(?:만|뒤|후|도\\s*안|안에|사이|간격|차이|컷)")

        /** 확인을 마친 시간 간격 표현을 숫자 검사에서 빼려고 지운 문장. 간격 수는 [ReportGrounds.inventedNumberIn]이 다시 따지지 않는다. */
        fun withoutGaps(sentence: String): String = GAP.replace(sentence, " ")

        private val BURST_WORD = Regex("연달아|연속으로|연타|잇달아|잇따라|몰아서 보냈|몰아 보냈")

        /** 서버가 센 연타 수를 그대로 쓴 꼴(`최고 8연타`). */
        private val COUNTED_RUN = Regex("(\\d+)\\s*연타")
        private val PROPOSAL_VERB = Regex("제안했|제안한|먼저 꺼냈|먼저 꺼낸|먼저 제안|하자고 했|하자고 한|추진했|추진한")

        /** 다른 사람을 주어로 쓴 제안 문장의 표지. 이런 문장은 제안한 사람을 바로 적은 것이라 받는다. */
        private val PARTNER_SUBJECTS = listOf("다른 사람", "상대", "친구", "누군가", "누가")

        /** 제안 말 자체의 줄기. 다른 사람이 먼저 쓴 낱말로 치지 않는다. */
        private val PROPOSAL_STEMS = setOf("제안", "먼저", "꺼냈", "꺼낸", "하자", "추진", "이분")
    }
}
