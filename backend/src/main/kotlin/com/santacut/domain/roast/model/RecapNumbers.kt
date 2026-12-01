package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReading

/**
 * 리캡 숫자 카드에 실을 서버 숫자와 고정문. 조서 집계에서 바로 만들고 AI를 부르지 않는다.
 * 큰 숫자 하나(올해 보낸 말풍선 수), 보통 사람과의 비교 하나([ChipNote] 규칙), 최장 연속 일수 한 줄, 구간별 산타 혼잣말로 이뤄진다.
 *
 * @property messageCount 본인 말풍선 수(사진·이모티콘 자리표시 포함)
 * @property reading 말풍선 수 지표(message_count)의 기준 분포 읽기. 말풍선이 그 지표의 최소 메시지 수에 못 미칠 때만 null이다
 *   (사전에 message_count가 없으면 사전을 읽을 때 실패한다, [com.santacut.domain.dossier.model.MetricSpecs.violations]).
 * @property longestStreakDays 최장 연속 일수. 이 값을 세기 전에 저장한 집계면 null이다.
 *
 * 대화 종류(groupChat)는 여럿이면 true, 둘이면 false, 모르면 null이고 여럿으로 본다. 둘이면 단톡 대신 갠톡이라 쓴다.
 */
data class RecapNumbers(
    val messageCount: Int,
    val reading: MetricReading?,
    val longestStreakDays: Int?,
) {
    /** 첫 박자 문구(예: 올해 단톡방에 보낸 말풍선은…). 다음 박자에 [bigValue]가 터진다. 둘이 나눈 대화면 단톡방 대신 갠톡이라 쓴다. */
    fun teaser(groupChat: Boolean?): String = TEASER_PREFIX + (if (groupChat == false) PAIR_ROOM else GROUP_ROOM_FULL) + TEASER_SUFFIX

    /** 큰 숫자. 천 단위 쉼표를 붙인다(3,412개). */
    fun bigValue(): String = DossierFormat.amount(messageCount.toDouble(), PIECES)

    /**
     * 보통 사람과의 비교. 기록 카드와 같은 규칙([ChipNote.ofStat], 예: 남들의 2.3배, 상위 20%급)이라 "상위 43%급" 같은 밋밋한 중간은 null이다.
     * 리캡은 축하하는 자리라(오너 방향 2026-12-02) 보통보다 많이 보낸 쪽(백분위 [MIDDLE_PERCENTILE] 이상)만 견주고, 적게 보낸 쪽은 null이다.
     * 기준 분포로 읽을 수 없어도 null이다.
     */
    fun comparison(): String? = reading?.takeIf { found -> found.percentileRank() >= MIDDLE_PERCENTILE }
        ?.let { found -> ChipNote.ofStat(found.percentileRank(), found.medianMultiple()) }

    /**
     * 최장 연속 일수 한 줄(20자 이하). 하루뿐이면 깎아내리지 않는 고정문, 30일 이상이면 개근상, 100일 이상이면 상주로 부른다.
     * 값이 없거나 0이면 null이다. 분석 기간이 한 해라 366일을 넘지 않지만, 20자 상한을 지키려고 [MAX_SHOWN_DAYS]일에서 자른다.
     */
    fun streakLine(groupChat: Boolean?): String? {
        val days = longestStreakDays?.takeIf { value -> value > 0 }?.coerceAtMost(MAX_SHOWN_DAYS) ?: return null
        val amount = DossierFormat.amount(days.toDouble(), DAYS)
        return when {
            days == 1 -> SINGLE_DAY_STREAK
            days >= RESIDENT_DAYS -> STREAK_PREFIX + amount + RESIDENT_INFIX + roomWord(groupChat) + RESIDENT_SUFFIX
            days >= PERFECT_ATTENDANCE_DAYS -> STREAK_PREFIX + amount + ATTENDANCE_INFIX + roomWord(groupChat) + ATTENDANCE_SUFFIX
            else -> STREAK_PREFIX + amount + COMMUTE_INFIX + roomWord(groupChat) + COMMUTE_SUFFIX
        }
    }

    /** 말풍선 수 구간([VolumeBucket])의 산타 혼잣말. 시드 [seed]로 후보 하나를 고른다. */
    fun santaAside(seed: Int): String = bucket().asideOf(seed)

    /** 말풍선 수 구간. 읽기가 없으면(최소 메시지 수 미달) 적게 보낸 구간이다. */
    fun bucket(): VolumeBucket = VolumeBucket.of(reading?.percentileRank())

    /** 말수 적은 사람인지(말풍선 [QUIET_MESSAGES]개 아래). 리캡 덱을 여덟 장 안으로 줄인다. */
    fun isQuiet(): Boolean = messageCount < QUIET_MESSAGES

    /** 최장 연속 일수 표시(예: 23일). 이틀 이상 이어 간 적이 없으면 자랑할 거리가 아니라 null이다. */
    private fun streakValue(): String? =
        longestStreakDays?.takeIf { days -> days >= MIN_TRAIT_STREAK_DAYS }?.coerceAtMost(MAX_SHOWN_DAYS)?.let { days -> DossierFormat.amount(days.toDouble(), DAYS) }

    /** 요약 칸·캐릭터 특징의 말풍선 수 사실. */
    fun messageFact(): RecapFact = RecapFact(DossierMetric.MESSAGE_COUNT.key, HIGHLIGHT_LABEL, bigValue(), HIGHLIGHT_LABEL + " " + bigValue())

    /** 요약 칸·캐릭터 특징의 최장 연속 사실. 이틀 이상 이어 간 적이 없으면 null이다. */
    fun streakFact(): RecapFact? = streakValue()?.let { value -> RecapFact(STREAK_KEY, STREAK_HIGHLIGHT_LABEL, value, STREAK_PREFIX + value + STREAK_TRAIT_SUFFIX) }

    private fun roomWord(groupChat: Boolean?): String = if (groupChat == false) PAIR_ROOM else GROUP_ROOM

    companion object {
        /** 이 백분위 아래(보통보다 적게 보냄)는 비교 문구를 싣지 않는다. */
        private const val MIDDLE_PERCENTILE = 50.0

        /** 연속 한 줄에 찍는 일수 상한. 세 자리면 가장 긴 문구도 20자 안이다. */
        private const val MAX_SHOWN_DAYS = 999

        /** 이 수 아래로 보낸 사람은 말수 적은 사람이다(리캡 계획 2.10). */
        const val QUIET_MESSAGES = 300

        /** 요약 칸에서 말풍선 수 이름. */
        const val HIGHLIGHT_LABEL = "말풍선"

        /** 요약 칸에서 최장 연속 일수 이름. */
        const val STREAK_HIGHLIGHT_LABEL = "최장 연속"
        private const val MIN_TRAIT_STREAK_DAYS = 2
        private const val STREAK_KEY = "longest_streak_days"
        private const val STREAK_TRAIT_SUFFIX = " 연속"

        /** 연속 한 줄 길이 상한. */
        const val MAX_STREAK_LENGTH = 20
        private const val PERFECT_ATTENDANCE_DAYS = 30
        private const val RESIDENT_DAYS = 100
        private const val TEASER_PREFIX = "올해 "
        private const val TEASER_SUFFIX = "에 보낸 말풍선은…"
        private const val GROUP_ROOM = "단톡"
        private const val GROUP_ROOM_FULL = "단톡방"
        private const val PAIR_ROOM = "갠톡"
        private const val PIECES = "개"
        private const val DAYS = "일"
        private const val STREAK_PREFIX = "최장 "
        private const val COMMUTE_INFIX = " 연속 "
        private const val COMMUTE_SUFFIX = " 출근"
        private const val ATTENDANCE_INFIX = " 연속, "
        private const val ATTENDANCE_SUFFIX = " 개근상"
        private const val RESIDENT_INFIX = " 연속, 거의 "
        private const val RESIDENT_SUFFIX = " 상주"
        private const val SINGLE_DAY_STREAK = "연속 출근은 1일, 자유로운 영혼"

        /**
         * 조서 집계 [stats]와 그 집계의 말풍선 수 지표 읽기 [reading](없으면 null)으로 만든다.
         */
        fun of(stats: DossierStats, reading: MetricReading?): RecapNumbers =
            RecapNumbers(stats.messageCount(), reading, stats.volume.longestStreakDays)
    }
}
