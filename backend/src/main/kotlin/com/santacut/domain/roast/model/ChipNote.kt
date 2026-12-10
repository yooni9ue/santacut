package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
import kotlin.math.roundToInt

/**
 * 근거 카드 칩 아래·기록 카드·숫자 카드에 붙는 비교 문구(chip_note, comparison)를 만드는 규칙. 숫자는 늘 서버가 센 값이다.
 *
 * 견주는 집단은 실제로 센 사람들만 쓴다(2026-12-10 오너 규칙: 검증하지 않은 비교 집단 금지). 그래서 손으로 정한 기준 분포(metrics.json의 p10·p50·p90,
 * phrases.json의 보통 빈도)와 견준 '보통 사람의 N배', '상위 8%급', '100명 중 N명꼴'은 쓰지 않는다. 기준 분포는 카드를 고르는 데만 쓴다.
 * 남는 비교는 같은 방 사람들과 견준 꼴이고, 늘 분모를 밝힌다: "나를 뺀 4명 평균의 2.1배", "나를 뺀 5명 비율의 2.1배", "이 방에선 나만 씀",
 * 둘이 나눈 대화면 "상대의 2.1배", "상대는 0번"이다. 방 집계가 없으면 본인 값만 쓰는 "말풍선 N개 중 1개꼴", "내 평소의 N배"만 남는다.
 * 견줄 근거가 없으면 null이다.
 */
object ChipNote {
    /** 배수가 이 이상일 때만 배수로 말한다. */
    private const val MULTIPLE_MIN = 1.5

    /** 배수가 이 이상이면 소수점을 떼고 정수로 찍는다(12배). */
    private const val WHOLE_MULTIPLE = 10.0

    /** 입버릇 배수가 이 이상이면 기준이 아주 작은 말이라 '10배 이상'으로 묶는다. */
    private const val MAX_PHRASE_MULTIPLE = 10

    /** 이 배수부터 [MAX_PHRASE_MULTIPLE]배 이상으로 묶는다. 소수 첫째 자리로 반올림하면 10이 되는 값(9.95~)이 '10배'로 찍혀 '10배 이상'과 어긋나지 않게 한다. */
    private const val CAPPED_FROM = 9.95

    /** 말풍선 몇 개 중 하나꼴인지가 이 이하일 때만 '말풍선 N개 중 1개꼴'로 말한다. 그보다 드물면 와닿지 않는다. */
    private const val MAX_EVERY = 50
    private const val MIN_EVERY = 2

    /** 예전 결과의 기준 분포 비교 문구가 적은 쪽을 말하는지 알아보는 머리말·꼬리말. 새 결과는 [RoastChip.low]로 알아본다. */
    private const val LEGACY_BOTTOM = "하위 "
    private const val LEGACY_FRACTION = "분의 1"
    private const val LEGACY_RARITY = "100명 중 "

    private const val EXCEPT_ME = "나를 뺀 "
    private const val AVERAGE_SUFFIX = "명 평균의 "
    private const val RATIO_SUFFIX = "명 비율의 "
    private const val PARTNER = "상대의 "
    private const val ROOM_ONLY_PHRASE = "이 방에선 나만 씀"
    private const val ROOM_ONLY = "이 방에선 나뿐"
    private const val PARTNER_NONE = "상대는 0번"
    private const val TIMES = "배"
    private const val AT_LEAST = "배 이상"
    private const val TOP_PHRASE = "내 최다 입버릇"
    private const val EVERY_PREFIX = "말풍선 "
    private const val EVERY_SUFFIX = "개 중 1개꼴"
    private const val NONE_SUFFIX = "개 중 0번"
    private const val OWN_PREFIX = "내 평소의 "

    /**
     * 입버릇 칩의 비교 문구. 본인이 가장 많이 친 입버릇이면([top]) '내 최다 입버릇'이고, 아니면 본인 메시지 [messageCount]개에서 [count]번 친 빈도를
     * 말풍선 몇 개 중 하나꼴로 말한다. 견줄 수 없으면 null이다.
     */
    fun ofPhrase(top: Boolean, count: Int, messageCount: Int): String? {
        if (top) return TOP_PHRASE
        if (count <= 0 || messageCount <= 0) return null
        return everyOf(count, messageCount)
    }

    /**
     * 입버릇 [key]를 [count]번 친 사람의 비교 문구. 기록 카드·근거 칩·결론이 한 입버릇에 늘 같은 값을 찍게 이 하나로 낸다.
     * 방 집계 [room]에 그 입버릇의 남들 횟수가 있고 남들 글 메시지가 넉넉하면([RoomStats.comparesPhrases]) 방과 견준다:
     * 남들이 한 번도 안 썼으면(개수 0) "이 방에선 나만 씀"(둘이면 "상대는 0번"), 아니면 본인 횟수가 남들 한 사람 평균 횟수(남들 횟수 ÷ 말풍선
     * [RoomStats.ACTIVE_MIN_MESSAGES]개 이상 보낸 남들 수, [RoomStats.averageDivisor])의 몇 배인지 분모와 함께 "나를 뺀 4명 평균의 2.1배"로 말한다
     * (둘이면 "상대의 2.1배", [MAX_PHRASE_MULTIPLE]배 이상은 "나를 뺀 4명 평균의 10배 이상"으로 묶는다). [MULTIPLE_MIN]배에 못 미치거나 방 집계가 없으면
     * 본인 값만 쓰는 "말풍선 N개 중 1개꼴"이다. [count]는 카드에 찍는 횟수, [messageCount]는 본인 글 메시지 수다.
     */
    fun ofPhraseIn(room: RoomStats?, key: String, count: Int, messageCount: Int): String? {
        val others = room?.takeIf(RoomStats::comparesPhrases)?.othersPhraseCount(key)
        if (room == null || others == null) return ofPhrase(false, count, messageCount)
        if (count <= 0 || messageCount <= 0) return null
        if (others == 0) return if (room.isPair()) PARTNER_NONE else ROOM_ONLY_PHRASE
        val multiple = count.toDouble() * room.averageDivisor() / others
        return ofAverageCapped(multiple, room) ?: everyOf(count, messageCount)
    }

    /**
     * 시간대 비율 지표 [metricKey]를 방 남들과 견준 문구. 본인([stats]의 시간·요일 분포)과 남들([RoomStats.othersBuckets]) 모두 개수로 견준다:
     * 남들이 그 시간대에 한 번도 안 보냈으면(개수 0) "이 방에선 나뿐"(둘이면 "상대는 0번"), 아니면 (본인 칸 ÷ 본인 말풍선) ÷ (남들 칸 ÷ 남들 말풍선)의
     * 배수가 [MULTIPLE_MIN] 이상일 때 "나를 뺀 5명 비율의 2.1배"(둘이면 "상대의 2.1배")다. 분모는 본인을 뺀 사람 수([RoomStats.otherMembers])이고 그 사람들 말풍선을 합쳐 비율을 낸다.
     * 본인 칸이 0이거나 배수가 모자라면 null이다. 견줄 수 있는지는 [hasRoomRatio]로 먼저 가린다.
     */
    fun ofRoomRatio(stats: DossierStats, metricKey: String): String? {
        val room = stats.room ?: return null
        val metric = DossierMetric.ofKey(metricKey) ?: return null
        val mine = RoomBuckets.of(stats.clock.hourly, stats.clock.weekday) ?: return null
        val own = mine.countOf(metric)?.takeIf { count -> count > 0 } ?: return null
        val others = room.othersBuckets.countOf(metric) ?: return null
        if (others == 0) return if (room.isPair()) PARTNER_NONE else ROOM_ONLY
        val multiple = own.toDouble() * room.othersCount() / (mine.total.toDouble() * others)
        return multiple.takeIf { value -> value >= MULTIPLE_MIN }?.let { value -> ratioPrefix(room) + multipleOf(value) }
    }

    /** [stats]의 방 집계로 시간대 비율 지표 [metricKey]를 견줄 수 있는지. 남들 말풍선이 넉넉해야 한다([RoomStats.comparesBuckets]). */
    fun hasRoomRatio(stats: DossierStats, metricKey: String): Boolean {
        val room = stats.room?.takeIf(RoomStats::comparesBuckets) ?: return false
        return DossierMetric.ofKey(metricKey)?.let(room.othersBuckets::countOf) != null
    }

    /**
     * 같은 방 남들 한 사람 평균([RoomStats.averageMultipleOf])과 견준 배수 문구. [multiple]이 [MULTIPLE_MIN] 이상이면 분모를 밝힌 "나를 뺀 4명 평균의 2.1배"
     * (둘이 나눈 대화면 "상대의 2.1배"), 아니면 null이다. 사람 수는 평균에 넣은 사람 수([RoomStats.averageDivisor])다.
     */
    fun ofRoomAverage(multiple: Double, room: RoomStats): String? =
        multiple.takeIf { value -> value >= MULTIPLE_MIN }?.let { value -> averagePrefix(room) + multipleOf(value) }

    /** [ofRoomAverage]와 같되 [MAX_PHRASE_MULTIPLE]배 이상은 "나를 뺀 4명 평균의 10배 이상"으로 묶는다. */
    private fun ofAverageCapped(multiple: Double, room: RoomStats): String? =
        if (multiple >= CAPPED_FROM) averagePrefix(room) + MAX_PHRASE_MULTIPLE + AT_LEAST else ofRoomAverage(multiple, room)

    private fun averagePrefix(room: RoomStats): String = if (room.isPair()) PARTNER else EXCEPT_ME + room.averageDivisor() + AVERAGE_SUFFIX

    private fun ratioPrefix(room: RoomStats): String = if (room.isPair()) PARTNER else EXCEPT_ME + room.otherMembers() + RATIO_SUFFIX

    /** "말풍선 N개 중 1개꼴". 본인 값만 쓴다. 하나꼴 간격이 [MIN_EVERY]~[MAX_EVERY]가 아니면 null이다. */
    private fun everyOf(count: Int, messageCount: Int): String? {
        val every = (messageCount.toDouble() / count).roundToInt()
        return (EVERY_PREFIX + every + EVERY_SUFFIX).takeIf { every in MIN_EVERY..MAX_EVERY }
    }

    /**
     * 예전 결과(2026-12-10 전)의 비교 문구 [note]가 보통보다 적은 쪽을 말하는지("하위 5%급", "보통 사람의 3분의 1", "100명 중 5명꼴").
     * 대체 칭호·버릇 이름을 칩 방향에 맞출 때 쓴다. 새 결과는 [RoastChip.low]로 안다. 문구가 없으면 거짓이다.
     */
    fun isLowSide(note: String?): Boolean =
        note != null && (note.startsWith(LEGACY_BOTTOM) || note.endsWith(LEGACY_FRACTION) || note.startsWith(LEGACY_RARITY))

    /** [text]가 둘이 나눈 대화의 상대 말에서 나온 비교("상대의 N배", "상대는 0번")를 품는지. 공유 링크에서 뺄 때 쓴다. */
    fun isPartnerNote(text: String): Boolean = PARTNER in text || PARTNER_NONE in text

    /** 고마워 칩(한 번도 없음)의 비교 문구. 본인 글 메시지 [textCount]개 동안 한 번도 없었다는 말이다. 예: "말풍선 1,234개 중 0번" */
    fun ofThanks(textCount: Int): String =
        EVERY_PREFIX + DossierFormat.amount(textCount.toDouble(), NONE_SUFFIX)

    /** 본인 평소와 견준 비교 문구("내 평소의 9.2배"). 배수 [multiple]가 [MULTIPLE_MIN]보다 작으면 할 말이 없어 null이다. */
    fun ofOwnMultiple(multiple: Double?): String? =
        multiple?.takeIf { value -> value >= MULTIPLE_MIN }?.let { value -> OWN_PREFIX + multipleOf(value) }

    private fun multipleOf(multiple: Double): String =
        if (multiple >= WHOLE_MULTIPLE) DossierFormat.amount(multiple, TIMES) else DossierFormat.decimal(multiple, TIMES)
}
