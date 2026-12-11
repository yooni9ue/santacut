package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.RoomStats
import kotlin.math.roundToInt

/**
 * 숫자·기록 카드 아래에 붙는 보조 사실 후보(16차, 오너 요구 "고봉밥처럼 꽉꽉"). 조서 집계에서 셀 수 있는 값만 그대로 찍고 AI를 부르지 않는다.
 * 사실마다 어울리는 카드 종류([RecapDetail.kind])를 붙여 시간대 카드에는 시간 사실을, 날짜 카드에는 날짜 사실을 먼저 싣게 한다([RecapDetails]).
 * 이름은 짧게 줄여(피크, 피크 달, 최다일, 최장 길이) 한 줄이 [MAX_LENGTH]자 안에 들게 한다(16차 리뷰 L1). 최다일·최애 이모지는 그 기록 카드와 같은 지표 key라
 * 자기 카드의 큰 값을 되풀이하지 않는다(M3).
 * key는 기록 카드·요약 칸과 같은 지표 key를 써서 한 사실이 덱에서 두 장을 넘지 않게 센다. 값이 없거나 0이면 뺀다.
 */
object RecapDetailFacts {
    /** 보조 사실 한 줄 글자 수 상한. */
    const val MAX_LENGTH = 18

    const val BUSIEST_MONTH_KEY = "busiest_month"
    const val ROOM_RANK_KEY = "room_rank"
    const val STREAK_KEY = "longest_streak_days"
    const val THANKS_KEY = "thanks_count"

    private const val PIECES = "개"
    private const val TIMES = "번"
    private const val DAYS = "일"
    private const val LETTERS = "자"
    private const val PERCENT = 100.0
    private const val SPACE = " "
    private const val DOT = " · "
    private const val QUOTE = "'"
    private const val PHRASE_LABEL = "입버릇"
    private const val MIN_PHRASE_COUNT = 5
    private const val MAX_PHRASES = 4
    private const val MIN_BURST = 3
    private const val MIN_STREAK = 2
    private const val MIN_LAUGH_RUN = 3

    /**
     * 답장 간격 사실을 싣는 상한(분). 옛 집계는 10분 넘게 조용했던 간격만 모아 밤을 넘긴 간격이 중앙값이 되었다('답장 보통 53시간 20분대', 17차).
     * 지금 집계는 3시간 안의 간격만 재므로 이를 넘는 값은 옛 집계에서 온 믿을 수 없는 값이라 뺀다.
     */
    private const val MAX_REPLY_MINUTES = 180

    /** 집계 [stats]의 보조 사실 후보. 입버릇은 내세우지 않는 말 [unheadlined]을 빼고 많이 친 순으로 [MAX_PHRASES]개까지다. 순서가 곧 쓰는 순서다. */
    fun of(stats: DossierStats, unheadlined: Set<String> = emptySet()): List<RecapDetail> =
        (time(stats) + days(stats) + habit(stats, unheadlined) + style(stats) + room(stats.room, stats.messageCount()))
            .filter { detail -> detail.fact.trait.length <= MAX_LENGTH }

    private fun time(stats: DossierStats): List<RecapDetail> {
        val clock = stats.clock
        val peak = clock.peakHour?.let { hour ->
            clock.hourly.getOrNull(hour)?.takeIf { count -> count > 0 }?.let { count ->
                detail(DossierMetric.PEAK_HOUR.key, "피크", RecapTimeRule.hourLabel(hour) + DOT + amount(count), RecapStatKind.TIME)
            }
        }
        return listOfNotNull(
            peak,
            ratio(DossierMetric.NIGHT_RATIO.key, "새벽", clock.nightRatio, RecapStatKind.TIME),
            clock.weekendRatio()?.let { value -> ratio(DossierMetric.WEEKEND_RATIO.key, "주말", value, RecapStatKind.TIME) },
            clock.topWeekday()?.let { day -> detail(RecapExtraFacts.TOP_WEEKDAY_KEY, "단골", day + "요일", RecapStatKind.TIME) },
        )
    }

    private fun days(stats: DossierStats): List<RecapDetail> {
        val volume = stats.volume
        val month = stats.clock.busiestMonth?.let { found ->
            stats.clock.monthly.getOrNull(found - 1)?.takeIf { count -> count > 0 }?.let { count ->
                detail(BUSIEST_MONTH_KEY, "피크 달", DossierFormat.month(found) + DOT + amount(count), RecapStatKind.DAYS)
            }
        }
        return listOfNotNull(
            month,
            volume.busiestDay?.let { day -> detail(DossierMetric.BUSIEST_DAY_MULTIPLE.key, "최다일", DossierFormat.month(day.month) + DOT + amount(day.count), RecapStatKind.DAYS) },
            volume.activeDays.takeIf { days -> days > 0 }?.let { days -> detail(DossierMetric.ACTIVE_DAYS.key, "출석", DossierFormat.amount(days.toDouble(), DAYS), RecapStatKind.DAYS) },
            volume.longestStreakDays?.takeIf { days -> days >= MIN_STREAK }?.let { days ->
                detail(STREAK_KEY, "최장 연속", DossierFormat.amount(days.toDouble(), DAYS), RecapStatKind.DAYS)
            },
        )
    }

    private fun habit(stats: DossierStats, unheadlined: Set<String>): List<RecapDetail> {
        val phrases = stats.words.phrasesFrequent.byShownCount().toList()
            .filter { tally -> tally.key !in unheadlined && tally.shownCount() >= MIN_PHRASE_COUNT }
            .take(MAX_PHRASES)
            .map { tally -> phraseDetail(PhraseFactSpec.KEY_PREFIX + tally.key, QUOTE + tally.shownPhrase() + QUOTE + SPACE + DossierFormat.times(tally.shownCount())) }
        val laugh = stats.laugh
        return phrases + listOfNotNull(
            laugh.laughCount.takeIf { count -> count > 0 }?.let { count -> detail(DossierMetric.LAUGH_DENSITY.key, "ㅋㅎ", amount(count), RecapStatKind.HABIT) },
            laugh.laughMaxRun?.takeIf { run -> run.length >= MIN_LAUGH_RUN }?.let { run ->
                detail(DossierMetric.LAUGH_MAX_RUN.key, "최장 ㅋ", run.length.toString() + "연타", RecapStatKind.HABIT)
            },
            stats.emoji.top.top()?.let { top -> detail(DossierMetric.EMOJI_DENSITY.key, "최애", top.emoji + SPACE + DossierFormat.times(top.count), RecapStatKind.HABIT) },
        )
    }

    private fun style(stats: DossierStats): List<RecapDetail> {
        val style = stats.style
        val texts = stats.textCount()
        return listOfNotNull(
            style.longestMessageLength.takeIf { length -> length > 0 }?.let { length ->
                detail(DossierMetric.LONGEST_MESSAGE_LENGTH.key, "최장 길이", DossierFormat.amount(length.toDouble(), LETTERS), RecapStatKind.STYLE)
            },
            style.avgLength.takeIf { length -> length > 0 }?.let { length -> detail(DossierMetric.AVG_LENGTH.key, "평균", DossierFormat.decimal(length, LETTERS), RecapStatKind.STYLE) },
            style.burstMax.takeIf { count -> count >= MIN_BURST }?.let { count -> detail(DossierMetric.BURST_MAX.key, "최고", count.toString() + "연타", RecapStatKind.STYLE) },
            question(stats),
            counted(DossierMetric.EXCLAIM_RATIO.key, "느낌표", style.exclaimRatio, texts),
            (stats.messageCount() - texts).takeIf { count -> count > 0 }?.let { count ->
                detail(DossierMetric.MEDIA_RATIO.key, "사진·이모티콘", amount(count), RecapStatKind.STYLE)
            },
            stats.words.thanksCount?.takeIf { count -> count > 0 }?.let { count -> detail(THANKS_KEY, "고맙다는 말", DossierFormat.times(count), RecapStatKind.STYLE) },
            stats.words.kindWords.total().takeIf { count -> count > 0 }?.let { count ->
                detail(DossierMetric.KIND_WORDS_DENSITY.key, "다정한 말", DossierFormat.times(count), RecapStatKind.STYLE)
            },
            stats.reply.medianMinutes?.takeIf { minutes -> minutes <= MAX_REPLY_MINUTES }?.let { minutes -> detail(DossierMetric.REPLY_MEDIAN_MINUTES.key, "답장 보통", DossierFormat.minutes(minutes), RecapStatKind.STYLE) },
        )
    }

    /**
     * 방 순위(여럿이 나눈 대화). 둘이면 상대 말에서 나온 비교라 싣지 않는다. 모집단은 분석 기간에 이 방에서 한 번이라도 말한 사람([RoomStats.memberCount])이라
     * "이 방 참여자 5명 중 1위"로 밝힌다.
     */
    private fun room(room: RoomStats?, messageCount: Int): List<RecapDetail> {
        val group = room?.takeUnless(RoomStats::isPair)?.takeIf { messageCount > 0 } ?: return emptyList()
        return listOf(detail(ROOM_RANK_KEY, "이 방 참여자", group.memberCount.toString() + "명 중 " + group.selfRank + "위", null))
    }

    /**
     * 물음표 말풍선 사실(`물음표 82개 · 33.6%`, 이슈 #232에서 괄호 대신 가운뎃점으로 잇는다). 개수는 센 값([com.santacut.domain.dossier.model.MessageStyle.questionCount]) 그대로이고, 비율은 같은 개수를
     * 본인 말풍선 전부로 나눈 값을 소수 첫째 자리로 쓴다. 이슈 #226 전에는 비율에 글 메시지 수를 곱해 82개를 81개로 찍었다. 개수를 세기 전 집계는 비율에 본인 말풍선 수를 곱한다.
     * 0개면 null이다.
     */
    private fun question(stats: DossierStats): RecapDetail? {
        val ratio = stats.style.questionRatio
        val count = stats.style.questionCount ?: (ratio * stats.messageCount()).roundToInt()
        return count.takeIf { found -> found > 0 }?.let { found ->
            detail(DossierMetric.QUESTION_RATIO.key, "물음표", DossierFormat.countedShare(found, DossierFormat.percentTenth(ratio * PERCENT)), RecapStatKind.STYLE)
        }
    }

    /** 비율 [ratio]를 글 메시지 [texts]개에 곱한 개수 사실. 0개면 null이다. */
    private fun counted(key: String, label: String, ratio: Double, texts: Int): RecapDetail? =
        (ratio * texts).roundToInt().takeIf { count -> count > 0 }?.let { count -> detail(key, label, amount(count), RecapStatKind.STYLE) }

    private fun ratio(key: String, label: String, ratio: Double, kind: RecapStatKind): RecapDetail? =
        (ratio * PERCENT).roundToInt().takeIf { percent -> percent > 0 }?.let { percent -> detail(key, label, "$percent%", kind) }

    private fun amount(count: Int): String = DossierFormat.amount(count.toDouble(), PIECES)

    private fun detail(key: String, label: String, value: String, kind: RecapStatKind?): RecapDetail =
        RecapDetail(RecapFact(key, label, value, label + SPACE + value), kind)

    /** 입버릇 사실은 이름 없이 입버릇과 횟수만 찍는다('ㄱㄱ' 23번). */
    private fun phraseDetail(key: String, value: String): RecapDetail = RecapDetail(RecapFact(key, PHRASE_LABEL, value, value), RecapStatKind.HABIT)
}
