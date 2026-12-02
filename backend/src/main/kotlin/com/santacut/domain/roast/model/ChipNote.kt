package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * 근거 카드 칩 아래에 붙는 비교 문구(chip_note)를 만드는 규칙. 숫자는 늘 서버가 기준 분포와 견줘 낸 값이다.
 * 기준 분포(metrics.json의 p10·p50·p90)는 보통 사용자를 어림해 손으로 정한 값이지 실제 참가자 전체가 아니다. 그래서 '전국' 같은 실제 순위처럼 읽히는 말은 쓰지 않고
 * 보통 사람과 견준 꼴('상위 8%급', '보통 사람의 2.4배')로만 말한다. '남들의'라고 쓰면 같은 방 사람들로 읽혀(13차 판정: 방 기준 2.1배인데 '남들의 14배') 쓰지 않는다.
 * 방 집계([RoomStats])가 있으면 같은 방 사람들과 견준 꼴("방 평균의 2.1배", "이 방에선 나만 씀", 둘이면 "상대의 2.1배", "상대는 0번")을 먼저 쓴다.
 * 견줄 근거가 없으면 null이다.
 */
object ChipNote {
    private const val MIDDLE = 50.0
    private const val MAX_PERCENTILE = 100.0
    private const val MIN_SHOWN = 1.0

    /** 상위·하위 비율이 이 이하면 배수보다 비율이 더 세게 읽혀 비율로 말한다. */
    private const val STRONG_PERCENT = 10.0

    /** 중앙값의 이 배수 이상이면 '보통 사람의 N배'로 말한다. */
    private const val MULTIPLE_MIN = 1.5

    /** 중앙값의 이 배수 이하이면 '보통 사람의 N분의 1'로 말한다. */
    private const val FRACTION_MAX = 0.5

    /** 중앙값의 이 배수(20분의 1)보다 작으면 'N분의 1'이 터무니없이 커져 비율로 말한다. */
    private const val FRACTION_MIN = 0.05

    /** 배수가 이 이상이면 소수점을 떼고 정수로 찍는다(남들의 12배). */
    private const val WHOLE_MULTIPLE = 10.0

    /** 입버릇이 보통의 이 배수 이상이면 '보통 사람의 N배'로 말한다. */
    private const val PHRASE_MULTIPLE_MIN = 2.0

    /** 입버릇이 보통의 이 배수 이상이면 기준이 아주 작은 말이라 '보통 사람의 10배 이상'으로 묶는다. */
    private const val MAX_PHRASE_MULTIPLE = 10.0

    /** 이 배수부터 [MAX_PHRASE_MULTIPLE]배 이상으로 묶는다. 소수 첫째 자리로 반올림하면 10이 되는 값(9.95~)이 '10배'로 찍혀 '10배 이상'과 어긋나지 않게 한다. */
    private const val CAPPED_FROM = 9.95

    /** 말풍선 몇 개 중 하나꼴인지가 이 이하일 때만 '말풍선 N개 중 1개꼴'로 말한다. 그보다 드물면 와닿지 않는다. */
    private const val MAX_EVERY = 50
    private const val MIN_EVERY = 2
    private const val PER_HUNDRED = 100.0

    private const val TOP = "상위 "
    private const val BOTTOM = "하위 "
    private const val OTHERS = "보통 사람의 "
    private const val ROOM_AVERAGE = "방 평균의 "
    private const val PARTNER = "상대의 "
    private const val ROOM_ONLY_PHRASE = "이 방에선 나만 씀"
    private const val ROOM_ONLY = "이 방에선 나뿐"
    private const val PARTNER_NONE = "상대는 0번"
    private const val TIMES = "배"
    private const val FRACTION = "분의 1"
    private const val ROUGHLY = "급"
    private const val TOP_PHRASE = "내 최다 입버릇"
    private const val EVERY_PREFIX = "말풍선 "
    private const val EVERY_SUFFIX = "개 중 1개꼴"
    private const val NONE_SUFFIX = "개 중 0번"

    /** 적은 쪽 백분위가 이 이하일 때만 드문 정도로 말한다. */
    private const val RARE_PERCENTILE = 25.0
    private const val RARITY_PREFIX = "100명 중 "
    private const val RARITY_SUFFIX = "명꼴"
    private const val OWN_PREFIX = "내 평소의 "

    /** 많은 쪽이라도 이 백분위 아래는 배수로 말할 수 있을 때만 기록 카드에 비교를 싣는다. */
    private const val DULL_TOP = 70.0

    /**
     * 기록 카드에 찍는 비율의 하한(상위 5%급, 100명 중 5명꼴). 기준 분포는 손으로 정한 p10·p50·p90을 넘어서면 끝값으로 잘려,
     * 그 너머의 "상위 1%급"은 실제보다 세게 읽힌다.
     */
    private const val STAT_MIN_SHOWN = 5.0
    private const val AT_LEAST = "배 이상"

    /**
     * 지표 칩의 비교 문구. 백분위 [percentile]이 50 이상이면 상위 비율(올림, 1% 이상), 아래면 하위 비율을 보통 사람과 견준 꼴('상위 8%급')로 말한다.
     * 비율이 [STRONG_PERCENT]% 이하면 비율로, 그렇지 않으면 중앙값 대비 배수 [multiple]가 넉넉히 클 때(작을 때) '보통 사람의 N배'('보통 사람의 N분의 1')로,
     * 그것도 아니면 비율로 말한다. 배수를 낼 수 없는 지표(시각 등)는 [multiple]이 null이다.
     */
    fun ofPercentile(percentile: Double, multiple: Double?): String {
        val high = percentile >= MIDDLE
        val percent = ceil(if (high) MAX_PERCENTILE - percentile else percentile).coerceAtLeast(MIN_SHOWN)
        val share = (if (high) TOP else BOTTOM) + DossierFormat.percent(percent) + ROUGHLY
        if (percent <= STRONG_PERCENT) return share
        return multipleText(high, multiple) ?: share
    }

    /**
     * 입버릇 칩의 비교 문구. 본인이 가장 많이 친 입버릇이면([top]) '내 최다 입버릇'이다. 아니면 본인 메시지 [messageCount]개에서 [count]번 친 빈도가
     * 보통 사람 100개당 [baselinePer100]번의 [PHRASE_MULTIPLE_MIN]배 이상일 때 '보통 사람의 N배'([MAX_PHRASE_MULTIPLE]배 이상은 '보통 사람의 10배 이상'으로 묶는다),
     * 그것도 아니면 말풍선 몇 개 중 하나꼴인지로 말한다. 견줄 수 없으면 null이다. 기준이 아주 작은 말은 배수가 터무니없이 커 과장으로 읽혀 묶는다.
     */
    fun ofPhrase(top: Boolean, count: Int, messageCount: Int, baselinePer100: Double): String? {
        if (top) return TOP_PHRASE
        if (count <= 0 || messageCount <= 0) return null
        val multiple = if (baselinePer100 > 0.0) count * PER_HUNDRED / messageCount / baselinePer100 else null
        if (multiple != null && multiple >= CAPPED_FROM) return ofAtLeast(MAX_PHRASE_MULTIPLE.toInt())
        if (multiple != null && multiple >= PHRASE_MULTIPLE_MIN) return OTHERS + multipleOf(multiple)
        return everyOf(count, messageCount)
    }

    /**
     * 입버릇 [key]를 [count]번 친 사람의 비교 문구. 기록 카드·근거 칩·결론이 한 입버릇에 늘 같은 값을 찍게 이 하나로 낸다.
     * 방 집계 [room]에 그 입버릇의 남들 횟수가 있고 남들 글 메시지가 넉넉하면([RoomStats.comparesPhrases]) 방과 견준다:
     * 남들이 한 번도 안 썼으면(개수 0) "이 방에선 나만 씀"(둘이면 "상대는 0번"), 아니면 본인 횟수가 남들 한 사람 평균 횟수(방 평균, 남들 횟수 ÷ 말풍선 10개 이상 보낸 남들 수, [RoomStats.averageDivisor])의
     * 몇 배인지다(둘이면 "상대의 N배", [MAX_PHRASE_MULTIPLE]배 이상은 "방 평균의 10배 이상"으로 묶는다). [MULTIPLE_MIN]배에 못 미치면 본인 값만 쓰는 "말풍선 N개 중 1개꼴"이다.
     * 숫자 카드의 "방 평균의 N배"(말풍선 수, 한 사람 평균)와 같은 정의다. 14차 판정 세 명 모두 "방 평균"을 한 사람 평균으로 읽었는데 메시지당 빈도로 견줘
     * '고마워' 55번이 2.2배로 찍혔다(한 사람 평균 기준 6.7배).
     * 방 집계가 없으면(옛 집계, 목록 밖 입버릇, 남들 표본이 적음) 보통 사람과 견준다([ofPhrase]). [count]는 카드에 찍는 횟수, [messageCount]는 본인 글 메시지 수다.
     */
    fun ofPhraseIn(room: RoomStats?, key: String, count: Int, messageCount: Int, baselinePer100: Double): String? {
        val others = room?.takeIf(RoomStats::comparesPhrases)?.othersPhraseCount(key)
        if (room == null || others == null) return ofPhrase(false, count, messageCount, baselinePer100)
        if (count <= 0 || messageCount <= 0) return null
        if (others == 0) return if (room.isPair()) PARTNER_NONE else ROOM_ONLY_PHRASE
        val multiple = count.toDouble() * room.averageDivisor() / others
        return ofRoomCapped(multiple, room.isPair()) ?: everyOf(count, messageCount)
    }

    /**
     * 시간대 비율 지표 [metricKey]를 방 남들과 견준 문구. 본인([stats]의 시간·요일 분포)과 남들([RoomStats.othersBuckets]) 모두 개수로 견준다:
     * 남들이 그 시간대에 한 번도 안 보냈으면(개수 0) "이 방에선 나뿐"(둘이면 "상대는 0번"), 아니면 (본인 칸 ÷ 본인 말풍선) ÷ (남들 칸 ÷ 남들 말풍선)의
     * 배수가 [MULTIPLE_MIN] 이상일 때 "방 평균의 N배"(둘이면 "상대의 N배")다. 본인 칸이 0이거나 배수가 모자라면 null이다. 견줄 수 있는지는 [hasRoomRatio]로 먼저 가린다.
     */
    fun ofRoomRatio(stats: DossierStats, metricKey: String): String? {
        val room = stats.room ?: return null
        val metric = DossierMetric.ofKey(metricKey) ?: return null
        val mine = RoomBuckets.of(stats.clock.hourly, stats.clock.weekday) ?: return null
        val own = mine.countOf(metric)?.takeIf { count -> count > 0 } ?: return null
        val others = room.othersBuckets.countOf(metric) ?: return null
        if (others == 0) return if (room.isPair()) PARTNER_NONE else ROOM_ONLY
        return ofRoom(own.toDouble() * room.othersCount() / (mine.total.toDouble() * others), room.isPair())
    }

    /** [stats]의 방 집계로 시간대 비율 지표 [metricKey]를 견줄 수 있는지. 남들 말풍선이 넉넉해야 한다([RoomStats.comparesBuckets]). */
    fun hasRoomRatio(stats: DossierStats, metricKey: String): Boolean {
        val room = stats.room?.takeIf(RoomStats::comparesBuckets) ?: return false
        return DossierMetric.ofKey(metricKey)?.let(room.othersBuckets::countOf) != null
    }

    /** 같은 방 사람들과 견준 배수 문구. [multiple]이 [MULTIPLE_MIN] 이상이면 "방 평균의 N배"(둘이 나눈 대화 [pair]면 "상대의 N배"), 아니면 null이다. */
    fun ofRoom(multiple: Double, pair: Boolean): String? =
        multiple.takeIf { value -> value >= MULTIPLE_MIN }?.let { value -> roomPrefix(pair) + multipleOf(value) }

    /** [ofRoom]과 같되 [MAX_PHRASE_MULTIPLE]배 이상은 "방 평균의 10배 이상"으로 묶는다. 보통 사람과 견준 입버릇 비교와 같은 상한이다. */
    private fun ofRoomCapped(multiple: Double, pair: Boolean): String? =
        if (multiple >= CAPPED_FROM) roomPrefix(pair) + MAX_PHRASE_MULTIPLE.toInt() + AT_LEAST else ofRoom(multiple, pair)

    private fun roomPrefix(pair: Boolean): String = if (pair) PARTNER else ROOM_AVERAGE

    /** "말풍선 N개 중 1개꼴". 본인 값만 쓴다. 하나꼴 간격이 [MIN_EVERY]~[MAX_EVERY]가 아니면 null이다. */
    private fun everyOf(count: Int, messageCount: Int): String? {
        val every = (messageCount.toDouble() / count).roundToInt()
        return (EVERY_PREFIX + every + EVERY_SUFFIX).takeIf { every in MIN_EVERY..MAX_EVERY }
    }

    /**
     * 비교 문구 [note]가 보통보다 적은 쪽을 말하는지("하위 5%급", "보통 사람의 3분의 1", "100명 중 5명꼴"). 대체 칭호·버릇 이름을 칩 방향에 맞출 때 쓴다
     * (15차: ㅋ 밀도 하위 5%급 칩에 '웃음폭발상', 'ㅋ 밀도 담당'처럼 많은 쪽 문구가 붙었다). 문구가 없으면 거짓이다.
     */
    fun isLowSide(note: String?): Boolean = note != null && (note.startsWith(BOTTOM) || note.endsWith(FRACTION) || note.startsWith(RARITY_PREFIX))

    /** [text]가 둘이 나눈 대화의 상대 말에서 나온 비교("상대의 N배", "상대는 0번")를 품는지. 공유 링크에서 뺄 때 쓴다. */
    fun isPartnerNote(text: String): Boolean = PARTNER in text || PARTNER_NONE in text

    /** 고마워 칩(한 번도 없음)의 비교 문구. 본인 글 메시지 [textCount]개 동안 한 번도 없었다는 말이다. 예: "말풍선 1,234개 중 0번" */
    fun ofThanks(textCount: Int): String =
        EVERY_PREFIX + DossierFormat.amount(textCount.toDouble(), NONE_SUFFIX)

    /**
     * 적은 쪽 기록을 드문 정도로 말하는 비교 문구(리캡 기록 카드). 백분위 [percentile]이 [RARE_PERCENTILE] 이하일 때만 "100명 중 N명꼴"(올림, [STAT_MIN_SHOWN] 이상)이고,
     * 아니면 null이다. 적은 쪽을 "하위 N%급"·"남들의 N분의 1"로 말하면 깎아내리는 말이 되어 그 대신 쓴다.
     */
    fun ofRarity(percentile: Double): String? {
        if (percentile > RARE_PERCENTILE) return null
        return RARITY_PREFIX + ceil(percentile).coerceAtLeast(STAT_MIN_SHOWN).toInt() + RARITY_SUFFIX
    }

    /**
     * 리캡 기록 카드·숫자 카드의 비교 문구. 많은 쪽(백분위 50 이상)은 중앙값 배수 [multiple]가 [MULTIPLE_MIN] 이상이면 늘 "보통 사람의 N배"다.
     * 배수는 카드에 찍은 값으로 곧장 계산해 끝값에서 잘린 백분위보다 정직하다. 배수로 말할 수 없으면 백분위 [DULL_TOP] 이상일 때만 "상위 N%급"(하한 [STAT_MIN_SHOWN]%)이고,
     * 그 아래("상위 43%급" 같은 밋밋한 중간)는 null이다. 적은 쪽은 깎아내리지 않게 드문 정도([ofRarity])로만 말한다.
     */
    fun ofStat(percentile: Double, multiple: Double?): String? {
        if (percentile < MIDDLE) return ofRarity(percentile)
        if (multiple != null && multiple >= MULTIPLE_MIN) return OTHERS + multipleOf(multiple)
        if (percentile < DULL_TOP) return null
        return TOP + DossierFormat.percent(ceil(MAX_PERCENTILE - percentile).coerceAtLeast(STAT_MIN_SHOWN)) + ROUGHLY
    }

    /** 배수가 너무 커 그대로 찍으면 과장으로 읽힐 때 쓰는 비교 문구("보통 사람의 10배 이상"). */
    fun ofAtLeast(multiple: Int): String = OTHERS + multiple + AT_LEAST

    /** 본인 평소와 견준 비교 문구("내 평소의 9.2배"). 배수 [multiple]가 [MULTIPLE_MIN]보다 작으면 할 말이 없어 null이다. */
    fun ofOwnMultiple(multiple: Double?): String? =
        multiple?.takeIf { value -> value >= MULTIPLE_MIN }?.let { value -> OWN_PREFIX + multipleOf(value) }

    private fun multipleText(high: Boolean, multiple: Double?): String? = when {
        multiple == null || multiple <= 0.0 -> null
        high && multiple >= MULTIPLE_MIN -> OTHERS + multipleOf(multiple)
        !high && multiple in FRACTION_MIN..FRACTION_MAX -> OTHERS + floor(1.0 / multiple).toInt() + FRACTION
        else -> null
    }

    private fun multipleOf(multiple: Double): String =
        if (multiple >= WHOLE_MULTIPLE) DossierFormat.amount(multiple, TIMES) else DossierFormat.decimal(multiple, TIMES)
}
