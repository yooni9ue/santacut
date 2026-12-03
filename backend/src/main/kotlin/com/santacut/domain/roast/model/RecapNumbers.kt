package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.RoomStats
import com.santacut.domain.dossier.model.Slots
import kotlin.math.roundToInt

/**
 * 리캡 숫자 카드에 실을 서버 숫자와 고정문. 조서 집계에서 바로 만들고 AI를 부르지 않는다.
 * 큰 숫자 하나(올해 보낸 말풍선 수), 비교 하나(방 집계가 있으면 같은 방과, 없으면 보통 사람과), 최장 연속 일수 한 줄, 구간별 산타 혼잣말로 이뤄진다.
 *
 * @property messageCount 본인 말풍선 수(사진·이모티콘 자리표시 포함)
 * @property reading 말풍선 수 지표(message_count)의 기준 분포 읽기. 말풍선이 그 지표의 최소 메시지 수에 못 미칠 때만 null이다
 *   (사전에 message_count가 없으면 사전을 읽을 때 실패한다, [com.santacut.domain.dossier.model.MetricSpecs.violations]).
 * @property longestStreakDays 최장 연속 일수. 이 값을 세기 전에 저장한 집계면 null이다.
 * @property room 방 전체 집계(사람 수, 본인 순위, 방 말풍선 수). 이 값을 세기 전 집계거나 견줄 사람이 없으면 null이라 보통 사람과 견준다.
 *
 * 대화 종류(groupChat)는 여럿이면 true, 둘이면 false, 모르면 null이고 여럿으로 본다. 둘이면 단톡 대신 갠톡이라 쓴다. 방 집계가 있으면 그 사람 수(둘이면 둘이 나눈 대화)를 먼저 믿는다.
 */
data class RecapNumbers(
    val messageCount: Int,
    val reading: MetricReading?,
    val longestStreakDays: Int?,
    val room: RoomStats? = null,
) {
    /** 대화 종류. 방 집계가 있으면 사람 수로 정하고(둘이면 false), 없으면 저장한 [groupChat]이다. */
    fun groupChatOf(groupChat: Boolean?): Boolean? = room?.let { found -> !found.isPair() } ?: groupChat

    /** 첫 박자 문구(예: 올해 단톡방에 보낸 말풍선은…). 다음 박자에 [bigValue]가 터진다. 둘이 나눈 대화면 단톡방 대신 갠톡이라 쓴다. */
    fun teaser(groupChat: Boolean?): String = TEASER_PREFIX + (if (groupChatOf(groupChat) == false) PAIR_ROOM else GROUP_ROOM_FULL) + TEASER_SUFFIX

    /** 큰 숫자. 천 단위 쉼표를 붙인다(3,412개). */
    fun bigValue(): String = DossierFormat.amount(messageCount.toDouble(), PIECES)

    /**
     * 비교 한 줄. 방 집계 [room]이 있으면 같은 방과 견준다(13차 판정이 가장 크게 본 개선). 방 평균은 본인을 뺀 사람들의 한 사람 평균이다([RoomStats.averageMultipleOf]).
     * 둘이 나눈 대화면 "대화의 58%가 내 말"(1~99%로 자른다)이다. 여럿이면 방 순위("6명 중 2위")를 늘 붙인다(오너 규칙: 순위는 늘 보인다, 15차 리뷰).
     * 방 평균의 [ChipNote.ofRoom] 배수가 되면 "방 평균의 2.4배 · 이 방 5명 중 1위", 방 평균 이상이면 "단톡 지분 41% · 이 방 6명 중 2위",
     * 방 평균보다 적게 보냈으면 지분 대신 축하 톤의 짝 문구를 붙인 "이 방 6명 중 5위 · 말은 아껴 씀"이다. 방 순위는 "이 방"을 붙여 상단 바 참가자 순위와 가른다(16차).
     * 방 집계가 없으면 보통 사람과 견준다([globalComparison]).
     */
    fun comparison(): String? {
        val found = room ?: return globalComparison()
        val share = sharePercent() ?: return null
        if (found.isPair()) return PAIR_SHARE_PREFIX + share + PERCENT_UNIT + PAIR_SHARE_SUFFIX
        val rank = ROOM_PREFIX + found.memberCount + RANK_INFIX + found.selfRank + RANK_SUFFIX
        val multiple = found.averageMultipleOf(messageCount) ?: return rank
        if (multiple < AT_AVERAGE) return rank + RANK_JOIN + QUIET_RANK_NOTE
        ChipNote.ofRoom(multiple, false)?.let { note -> return note + RANK_JOIN + rank }
        return GROUP_SHARE_LABEL + SPACE + share + PERCENT_UNIT + RANK_JOIN + rank
    }

    /**
     * 공유 링크(남이 보는 화면)에 싣는 비교. 둘이 나눈 대화는 상대 말에서 나온 비교("대화의 58%가 내 말")를 남에게 보이지 않고 보통 사람과 견준 값을 쓴다.
     * 여럿이 나눈 대화는 [comparison]과 같다.
     */
    fun publicComparison(): String? = if (room?.isPair() == true) globalComparison() else comparison()

    /**
     * 보통 사람과의 비교. 기록 카드와 같은 규칙([ChipNote.ofStat], 예: 보통 사람의 2.3배, 상위 20%급)이라 "상위 43%급" 같은 밋밋한 중간은 null이고,
     * 리캡은 축하하는 자리라(오너 방향 2026-12-02) 보통보다 많이 보낸 쪽(백분위 [MIDDLE_PERCENTILE] 이상)만 견주며, 기준 분포로 읽을 수 없어도 null이다.
     */
    fun globalComparison(): String? = reading?.takeIf { read -> read.percentileRank() >= MIDDLE_PERCENTILE }
        ?.let { read -> ChipNote.ofStat(read.percentileRank(), read.medianMultiple()) }

    /**
     * 방 말풍선 가운데 본인 몫(%). 남이 있는 방이라 0%·100%로 읽히지 않게 [MIN_SHARE_PERCENT]~[MAX_SHARE_PERCENT]로 자른다. 방 집계가 없으면 null이다.
     */
    fun sharePercent(): Int? = room?.shareOf(messageCount)?.let { share -> (share * PERCENT).roundToInt().coerceIn(MIN_SHARE_PERCENT, MAX_SHARE_PERCENT) }

    /**
     * 판 깔기(총대) 유형을 붙여도 될 만큼 방을 이끈 흔적이 있는지. 둘이 나눈 대화면 아니다. 방 집계가 있으면 말풍선 수가 방 1위이거나
     * 방 평균(남들 한 사람 평균)의 [ORGANIZER_MULTIPLE]배 이상일 때, 없으면 말풍선 수가 적은 구간([VolumeBucket.LOW])이 아닐 때다.
     * 13차: 1:1·말수 적은 사람(6명 방에서 평균 남짓)에게 '총대 메는 애'가 붙었다.
     */
    fun organizerLike(groupChat: Boolean?): Boolean {
        if (groupChatOf(groupChat) == false) return false
        val found = room ?: return bucket() != VolumeBucket.LOW
        return found.leadsRoom() || (found.averageMultipleOf(messageCount) ?: 0.0) >= ORGANIZER_MULTIPLE
    }

    /**
     * 최장 연속 일수 한 줄(20자 이하). 하루뿐이면 깎아내리지 않는 고정문, 30일 이상이면 개근상, 100일 이상이면 상주로 부른다.
     * 값이 없거나 0이면 null이다. 분석 기간이 한 해라 366일을 넘지 않지만, 20자 상한을 지키려고 [MAX_SHOWN_DAYS]일에서 자른다.
     */
    fun streakLine(groupChat: Boolean?): String? {
        val days = longestStreakDays?.takeIf { value -> value > 0 }?.coerceAtMost(MAX_SHOWN_DAYS) ?: return null
        val chat = groupChatOf(groupChat)
        val amount = DossierFormat.amount(days.toDouble(), DAYS)
        return when {
            days == 1 -> SINGLE_DAY_STREAK
            days >= RESIDENT_DAYS -> STREAK_PREFIX + amount + RESIDENT_INFIX + roomWord(chat) + RESIDENT_SUFFIX
            days >= PERFECT_ATTENDANCE_DAYS -> STREAK_PREFIX + amount + ATTENDANCE_INFIX + roomWord(chat) + ATTENDANCE_SUFFIX
            else -> STREAK_PREFIX + amount + COMMUTE_INFIX + roomWord(chat) + COMMUTE_SUFFIX
        }
    }

    /**
     * 말풍선 수 구간([VolumeBucket])의 산타 혼잣말. 시드 [seed]로 덱 값([asideSlots])을 채울 수 있는 후보 하나를 고르고,
     * 덱 숫자 [facts]와 거꾸로인 방향 말([DirectionWord])은 고르지 않는다.
     */
    fun santaAside(seed: Int, facts: DeckFacts = deckFacts()): String = bucket().asideOf(seed, asideSlots(), DirectionWord.acceptor(facts))

    /** 혼잣말이 짚는 덱 값. 방 순위·지분·배수는 여럿이 나눈 대화에서 방 평균 이상일 때만, 최장 연속은 이틀 이상일 때만 싣는다. */
    private fun asideSlots(): Slots {
        val group = room?.takeUnless(RoomStats::isPair)
        val multiple = group?.averageMultipleOf(messageCount)?.takeIf { value -> value >= AT_AVERAGE }
        return Slots.of(
            VolumeBucket.COUNT to bigValue(),
            VolumeBucket.RANK to group?.let { found -> ROOM_PREFIX + found.memberCount + RANK_INFIX + found.selfRank + RANK_SUFFIX },
            VolumeBucket.SHARE to sharePercent()?.takeIf { multiple != null }?.let { share -> share.toString() + PERCENT_UNIT },
            VolumeBucket.STREAK to streakValue(),
            VolumeBucket.MULTIPLE to multiple?.let { value -> DossierFormat.decimal(value, TIMES) },
        )
    }

    /** 숫자 카드만으로 아는 덱 숫자(말풍선 수, 방 배수·지분). 숫자 카드 혼잣말의 방향 말 검사에 쓴다. */
    fun deckFacts(): DeckFacts = DeckFacts(
        messageCount, room?.takeUnless(RoomStats::isPair)?.averageMultipleOf(messageCount),
        room?.shareOf(messageCount)?.let { share -> (share * PERCENT).roundToInt() },
    )

    /**
     * 말풍선 수 구간. 방 집계가 있으면 방 안의 자리로 정한다([VolumeBucket.ofRoom]): 방 1위는 늘 많은 쪽이라 '말은 아껴도' 같은 과묵 혼잣말이 붙지 않는다.
     * 없으면 기준 분포 백분위이고, 읽기가 없으면(최소 메시지 수 미달) 적게 보낸 구간이다.
     */
    fun bucket(): VolumeBucket = room?.let { found -> VolumeBucket.ofRoom(found, messageCount) } ?: VolumeBucket.of(reading?.percentileRank())

    /** 말수 적은 사람인지(말풍선 [QUIET_MESSAGES]개 아래). 리캡 덱을 여덟 장 안으로 줄인다. */
    fun isQuiet(): Boolean = messageCount < QUIET_MESSAGES

    /** 최장 연속 일수 표시(예: 23일). 이틀 이상 이어 간 적이 없으면 자랑할 거리가 아니라 null이다. */
    private fun streakValue(): String? =
        longestStreakDays?.takeIf { days -> days >= MIN_TRAIT_STREAK_DAYS }?.coerceAtMost(MAX_SHOWN_DAYS)?.let { days -> DossierFormat.amount(days.toDouble(), DAYS) }

    /** 요약 칸·캐릭터 특징의 말풍선 수 사실. */
    fun messageFact(): RecapFact = RecapFact(DossierMetric.MESSAGE_COUNT.key, HIGHLIGHT_LABEL, bigValue(), HIGHLIGHT_LABEL + " " + bigValue())

    /**
     * 요약 칸의 방 지분 사실("단톡 지분 41%", 1:1은 "내 말 지분 58%"). 방 집계가 없거나, 단톡에서 방 평균보다 적게 보냈으면(깎아내리지 않게) null이다.
     * 숫자 카드 비교와 같은 값이다.
     */
    fun roomFact(): RecapFact? {
        val found = room ?: return null
        if (!found.isPair() && (found.averageMultipleOf(messageCount) ?: 0.0) < AT_AVERAGE) return null
        val share = sharePercent()?.let { value -> value.toString() + PERCENT_UNIT } ?: return null
        val label = if (found.isPair()) PAIR_SHARE_LABEL else GROUP_SHARE_LABEL
        return RecapFact(ROOM_SHARE_KEY, label, share, label + SPACE + share)
    }

    /** 요약 칸·캐릭터 특징의 최장 연속 사실. 이틀 이상 이어 간 적이 없으면 null이다. */
    fun streakFact(): RecapFact? = streakValue()?.let { value -> RecapFact(STREAK_KEY, STREAK_HIGHLIGHT_LABEL, value, STREAK_PREFIX + value + STREAK_TRAIT_SUFFIX) }

    private fun roomWord(groupChat: Boolean?): String = if (groupChat == false) PAIR_ROOM else GROUP_ROOM

    companion object {
        /** 이 백분위 아래(보통보다 적게 보냄)는 비교 문구를 싣지 않는다. */
        private const val MIDDLE_PERCENTILE = 50.0

        /** 방 평균보다 적게 보낸 사람의 순위 뒤에 붙는 짝 문구. 순위를 깎아내리는 말로 읽히지 않게 한다. */
        private const val QUIET_RANK_NOTE = "말은 아껴 씀"
        private const val MIN_SHARE_PERCENT = 1

        /** 방 평균과 같은 배수. 이보다 적게 보냈으면 단톡 지분을 싣지 않는다. */
        private const val AT_AVERAGE = 1.0
        private const val MAX_SHARE_PERCENT = 99
        private const val PERCENT_UNIT = "%"

        /** 방 1위가 아니어도 한 사람 평균의 이 배수 이상 보냈으면 방을 이끈 흔적으로 본다. */
        private const val ORGANIZER_MULTIPLE = 1.5
        private const val PERCENT = 100.0
        private const val PAIR_SHARE_PREFIX = "대화의 "
        private const val PAIR_SHARE_SUFFIX = "가 내 말"
        private const val SPACE = " "
        private const val GROUP_SHARE_LABEL = "단톡 지분"
        private const val PAIR_SHARE_LABEL = "내 말 지분"

        /** 방 지분 사실의 key. 지표 사전에는 없다. */
        const val ROOM_SHARE_KEY = "room_share"

        /** [text]가 둘이 나눈 대화의 내 말 지분("대화의 58%가 내 말", "내 말 지분 58%")을 품는지. 공유 링크에서 뺄 때 쓴다. */
        fun isPairShare(text: String): Boolean = PAIR_SHARE_SUFFIX in text || PAIR_SHARE_LABEL in text
        private const val RANK_JOIN = " · "
        /** 방 순위 앞말. 상단 바의 참가자 순위('참가자 4명 중 4등')와 헷갈리지 않게 방 순위임을 밝힌다(16차 프론트 확인). */
        private const val ROOM_PREFIX = "이 방 "
        private const val RANK_INFIX = "명 중 "
        private const val RANK_SUFFIX = "위"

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
        private const val TIMES = "배"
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
            RecapNumbers(stats.messageCount(), reading, stats.volume.longestStreakDays, stats.room)
    }
}
